package com.pingo.sync

import androidx.room.withTransaction
import com.pingo.core.auth.AuthRepository
import com.pingo.core.auth.SessionState
import com.pingo.core.data.categoria.CategoriaSeeder
import com.pingo.core.data.impl.ReconciliadorDeFaturasLocal
import com.pingo.core.data.impl.RoomTransacaoLocal
import com.pingo.core.data.recorrencia.MaterializarRecorrenciasUseCase
import com.pingo.core.data.voucher.MaterializarRecargasVencidasUseCase
import com.pingo.core.database.PingoDatabase
import com.pingo.core.datastore.SyncStatus
import com.pingo.core.datastore.UserPreferencesDataSource
import com.pingo.core.network.PingoApiClient
import com.pingo.core.network.sync.PublicIdAliasDto
import com.pingo.core.network.sync.PushChangesPayload
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.time.Instant
import javax.inject.Inject
import javax.inject.Singleton

fun interface SyncRunner {
    suspend fun run()
}

@Singleton
class SyncEngine @Inject constructor(
    private val api: PingoApiClient,
    private val database: PingoDatabase,
    private val preferences: UserPreferencesDataSource,
    private val authRepository: AuthRepository,
    private val deviceActivator: DeviceActivator,
    private val categoriaSeeder: CategoriaSeeder,
    private val extras: SyncEngineExtras = SyncEngineExtras(),
) : SyncRunner {
    private val clock = extras.clock
    private val agendadorDeAvisos = extras.agendadorDeAvisos
    private val agendadorDeAvisosDeEmprestimo = extras.agendadorDeAvisosDeEmprestimo
    private val applier = SyncApplier(database)
    private val syncMutex = Mutex()
    private val materializador = MaterializarRecargasVencidasUseCase(
        transacaoLocal = RoomTransacaoLocal(database),
        instrumentoDao = database.instrumentoDao(),
        recargaDao = database.recargaProgramadaVoucherDao(),
        lancamentoDao = database.lancamentoDao(),
        categoriaDao = database.categoriaDao(),
        clock = clock,
    )
    private val materializadorRecorrenciasFallback = MaterializarRecorrenciasUseCase(
        transacaoLocal = RoomTransacaoLocal(database),
        recorrenciaDao = database.recorrenciaDao(),
        ocorrenciaDao = database.ocorrenciaRecorrenciaDao(),
        lancamentoDao = database.lancamentoDao(),
        clock = clock,
    )
    private val reconciliadorDeFaturas = ReconciliadorDeFaturasLocal(
        instrumentoDao = database.instrumentoDao(),
        configuracaoCartaoDao = database.configuracaoCartaoDao(),
        faturaDao = database.faturaDao(),
        lancamentoDao = database.lancamentoDao(),
        clock = clock,
    )

    override suspend fun run() = syncMutex.withLock {
        if (authRepository.session.value != SessionState.LoggedIn || preferences.consentVersion() == null) {
            return@withLock
        }

        preferences.setSyncStatus(SyncStatus.RUNNING)

        try {
            runCatching { deviceActivator.activate() }.onFailure { exception ->
                if (exception is CancellationException) {
                    throw exception
                }
            }

            val inicio = clock.instant()
            val payload = coletar(preferences.pushCursor() ?: Instant.EPOCH)

            pull()
            categoriaSeeder.garantirPadroes(clock.instant())
            materializador()
            extras.materializadorRecorrencias?.invoke() ?: materializadorRecorrenciasFallback()
            push(payload = payload, inicio = inicio)
            agendadorDeAvisos.reconciliarTodas()
            agendadorDeAvisosDeEmprestimo.reconciliarTodos()

            preferences.setLastSyncAt(clock.instant())
            preferences.setSyncStatus(SyncStatus.IDLE)
        } catch (exception: CancellationException) {
            throw exception
        } catch (exception: Exception) {
            preferences.setSyncStatus(SyncStatus.FAILED)
            throw exception
        }
    }

    private suspend fun pull() {
        val result = api.pullChanges(preferences.pullCursor())

        applier.apply(result)

        result.proximoCursor?.let { cursor -> preferences.setPullCursor(cursor) }
    }

    private suspend fun push(payload: PushChangesPayload, inicio: Instant) {
        if (payload.isEmpty) {
            preferences.setPushCursor(inicio)
            return
        }

        val result = api.pushChanges(payload)

        aplicarAliases(result.aliases)
        preferences.setPushCursor(inicio)
    }

    private suspend fun coletar(desde: Instant): PushChangesPayload = PushChangesPayload(
        contas = database.contaDao().atualizadasDesde(desde).map { it.toChangeDto() },
        instrumentos = database.instrumentoDao().atualizadosDesde(desde).map { it.toChangeDto() },
        configuracoesCartao = database.configuracaoCartaoDao().atualizadasDesde(desde).map { it.toChangeDto() },
        categorias = database.categoriaDao().atualizadasDesde(desde).map { it.toChangeDto() },
        regrasCategoria = database.regraCategoriaDao().atualizadasDesde(desde).map { it.toChangeDto() },
        assinaturas = database.assinaturaDao().atualizadasDesde(desde).map { it.toChangeDto() },
        faturas = database.faturaDao().atualizadasDesde(desde).map { it.toChangeDto() },
        lancamentos = database.lancamentoDao().atualizadosDesde(desde).map { it.toChangeDto() },
        referenciasSaldoVoucher = database.referenciaSaldoVoucherDao().atualizadasDesde(desde).map { it.toChangeDto() },
        recargasProgramadasVoucher = database.recargaProgramadaVoucherDao().atualizadasDesde(desde).map { it.toChangeDto() },
        recorrencias = database.recorrenciaDao().atualizadasDesde(desde).map { it.toChangeDto() },
        ocorrenciasRecorrencia = database.ocorrenciaRecorrenciaDao().atualizadasDesde(desde).map { it.toChangeDto() },
        emprestimos = database.emprestimoDao().atualizadosDesde(desde).map { it.toChangeDto() },
        parcelasEmprestimo = database.parcelaEmprestimoDao().atualizadasDesde(desde).map { it.toChangeDto() },
    )

    private suspend fun aplicarAliases(aliases: List<PublicIdAliasDto>) {
        if (aliases.isEmpty()) {
            return
        }

        database.withTransaction {
            val faturasAfetadas = linkedSetOf<String>()
            for (alias in aliases) {
                val duplicado = database.lancamentoDao().buscar(alias.publicId)
                val dono = database.lancamentoDao().buscar(alias.ownerPublicId)

                if (duplicado != null && dono != null) {
                    val textoDoDuplicado = duplicado.textoBruto
                    if (dono.textoBruto == null && textoDoDuplicado != null) {
                        database.lancamentoDao().definirTextoBruto(dono.publicId, textoDoDuplicado)
                    }
                    duplicado.faturaPublicId?.let { faturasAfetadas.add(it) }
                    dono.faturaPublicId?.let { faturasAfetadas.add(it) }
                    database.lancamentoDao().repointarCompraPai(de = duplicado.publicId, para = dono.publicId)
                    database.lancamentoDao().repointarEstorno(de = duplicado.publicId, para = dono.publicId)
                    database.faturaDao().repointarPagamento(de = duplicado.publicId, para = dono.publicId)
                    database.referenciaSaldoVoucherDao().repointarLancamento(de = duplicado.publicId, para = dono.publicId)
                    database.recargaProgramadaVoucherDao().repointarLancamento(de = duplicado.publicId, para = dono.publicId)
                    database.ocorrenciaRecorrenciaDao().repointarLancamento(de = duplicado.publicId, para = dono.publicId)
                    database.parcelaEmprestimoDao().repointarLancamento(de = duplicado.publicId, para = dono.publicId)
                    database.lancamentoDao().apagar(duplicado.publicId)
                }
            }
            reconciliadorDeFaturas.recalcularTotais(faturasAfetadas)
        }
    }
}
