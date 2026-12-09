package com.pingo.core.database.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import com.pingo.core.database.entity.ParcelaEmprestimoEntity
import kotlinx.coroutines.flow.Flow
import java.time.Instant

@Dao
interface ParcelaEmprestimoDao {
    @Query("SELECT * FROM parcelas_emprestimo WHERE excluidoEm IS NULL ORDER BY dataVencimento ASC, numeroParcela ASC")
    fun observeNaoExcluidas(): Flow<List<ParcelaEmprestimoEntity>>

    @Query(
        """
        SELECT * FROM parcelas_emprestimo
        WHERE emprestimoPublicId = :emprestimoPublicId AND excluidoEm IS NULL
        ORDER BY numeroParcela ASC
        """,
    )
    fun observePorEmprestimo(emprestimoPublicId: String): Flow<List<ParcelaEmprestimoEntity>>

    @Query(
        """
        SELECT * FROM parcelas_emprestimo
        WHERE emprestimoPublicId = :emprestimoPublicId AND excluidoEm IS NULL
        ORDER BY numeroParcela ASC
        """,
    )
    suspend fun listarPorEmprestimo(emprestimoPublicId: String): List<ParcelaEmprestimoEntity>

    @Query("SELECT * FROM parcelas_emprestimo WHERE excluidoEm IS NULL ORDER BY dataVencimento ASC, numeroParcela ASC")
    suspend fun listarNaoExcluidas(): List<ParcelaEmprestimoEntity>

    @Query("SELECT * FROM parcelas_emprestimo WHERE publicId = :publicId")
    suspend fun buscar(publicId: String): ParcelaEmprestimoEntity?

    @Query("SELECT * FROM parcelas_emprestimo WHERE atualizadoEm >= :desde")
    suspend fun atualizadasDesde(desde: Instant): List<ParcelaEmprestimoEntity>

    @Upsert
    suspend fun upsert(parcela: ParcelaEmprestimoEntity)

    @Upsert
    suspend fun upsertAll(parcelas: List<ParcelaEmprestimoEntity>)

    @Query("UPDATE parcelas_emprestimo SET lancamentoPublicId = :para WHERE lancamentoPublicId = :de")
    suspend fun repointarLancamento(de: String, para: String)

    @Query("UPDATE parcelas_emprestimo SET excluidoEm = :quando, atualizadoEm = :quando WHERE publicId = :publicId")
    suspend fun marcarExcluida(publicId: String, quando: Instant)
}
