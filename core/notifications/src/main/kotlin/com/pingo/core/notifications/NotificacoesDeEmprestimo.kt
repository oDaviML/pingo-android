package com.pingo.core.notifications

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.pingo.core.model.emprestimo.Emprestimo
import com.pingo.core.model.emprestimo.ParcelaEmprestimo
import com.pingo.core.model.emprestimo.StatusConferenciaFolha
import com.pingo.core.ui.Valores
import java.time.format.DateTimeFormatter
import java.util.Locale

object NotificacoesDeEmprestimo {
    const val CANAL = "pingo_avisos_emprestimos"
    private const val CANAL_NOME = "Empréstimos e Consignado"
    private const val CANAL_DESCRICAO = "Lembretes de vencimento e conferência de desconto em folha do Consignado CLT."
    private const val ID_BASE = 4000
    private const val ID_FAIXA = 1_000_000
    private val FORMATO_DATA = DateTimeFormatter.ofPattern("dd/MM/yyyy", Locale.forLanguageTag("pt-BR"))

    fun criarCanal(context: Context) {
        val gerenciador = context.getSystemService(NotificationManager::class.java)
        val canal = NotificationChannel(CANAL, CANAL_NOME, NotificationManager.IMPORTANCE_DEFAULT).apply {
            description = CANAL_DESCRICAO
        }
        gerenciador.createNotificationChannel(canal)
    }

    fun idDe(parcelaPublicId: String): Int = ID_BASE + (parcelaPublicId.hashCode() and Int.MAX_VALUE) % ID_FAIXA

    fun construir(context: Context, emprestimo: Emprestimo, parcela: ParcelaEmprestimo): Notification {
        val valor = Valores.formatar(parcela.valorNominalCentavos)
        val data = FORMATO_DATA.format(parcela.dataVencimento)
        val titulo = when {
            parcela.statusConferenciaFolha == StatusConferenciaFolha.AGUARDANDO_REEMBOLSO ->
                "Conferir reembolso do consignado"
            emprestimo.descontoEmFolha -> "Conferir desconto em folha (CLT)"
            else -> "Parcela de empréstimo próxima"
        }
        val texto = when {
            parcela.statusConferenciaFolha == StatusConferenciaFolha.AGUARDANDO_REEMBOLSO ->
                "${emprestimo.apelido} · Parcela ${parcela.numeroParcela}/${emprestimo.totalParcelas} ($valor) antecipada; " +
                    "confira eventual reembolso no holerite."
            emprestimo.descontoEmFolha ->
                "${emprestimo.apelido} · Parcela ${parcela.numeroParcela}/${emprestimo.totalParcelas} ($valor) em $data. " +
                    "Confira no holerite e no app do banco."
            else -> "${emprestimo.apelido} · Parcela ${parcela.numeroParcela}/${emprestimo.totalParcelas} ($valor) vence em $data."
        }
        val deepLinkIntent = Intent(Intent.ACTION_VIEW, Uri.parse("pingo://emprestimos/${emprestimo.publicId}")).apply {
            setPackage(context.packageName)
            addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            idDe(parcela.publicId),
            deepLinkIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        return NotificationCompat.Builder(context, CANAL)
            .setSmallIcon(R.drawable.ic_captura)
            .setContentTitle(titulo)
            .setContentText(texto)
            .setStyle(NotificationCompat.BigTextStyle().bigText(texto))
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .build()
    }

    fun postar(context: Context, emprestimo: Emprestimo, parcela: ParcelaEmprestimo): Boolean {
        val gerenciador = NotificationManagerCompat.from(context)
        val permitida = gerenciador.areNotificationsEnabled() &&
            NotificacoesDeAssinatura.permissaoPostNotificationsConcedida(context)
        if (!permitida) {
            return false
        }
        criarCanal(context)
        return try {
            gerenciador.notify(idDe(parcela.publicId), construir(context, emprestimo, parcela))
            true
        } catch (_: SecurityException) {
            false
        }
    }
}
