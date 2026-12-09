package com.pingo.core.database.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import com.pingo.core.database.entity.EmprestimoEntity
import kotlinx.coroutines.flow.Flow
import java.time.Instant

@Dao
interface EmprestimoDao {
    @Query("SELECT * FROM emprestimos WHERE excluidoEm IS NULL ORDER BY dataContratacao DESC, publicId ASC")
    fun observeNaoExcluidos(): Flow<List<EmprestimoEntity>>

    @Query("SELECT * FROM emprestimos WHERE publicId = :publicId AND excluidoEm IS NULL")
    fun observePorPublicId(publicId: String): Flow<EmprestimoEntity?>

    @Query("SELECT * FROM emprestimos WHERE excluidoEm IS NULL ORDER BY dataContratacao DESC, publicId ASC")
    suspend fun listarNaoExcluidos(): List<EmprestimoEntity>

    @Query("SELECT * FROM emprestimos WHERE publicId = :publicId")
    suspend fun buscar(publicId: String): EmprestimoEntity?

    @Query("SELECT * FROM emprestimos WHERE atualizadoEm >= :desde")
    suspend fun atualizadosDesde(desde: Instant): List<EmprestimoEntity>

    @Upsert
    suspend fun upsert(emprestimo: EmprestimoEntity)

    @Upsert
    suspend fun upsertAll(emprestimos: List<EmprestimoEntity>)

    @Query("UPDATE emprestimos SET excluidoEm = :quando, atualizadoEm = :quando WHERE publicId = :publicId")
    suspend fun marcarExcluido(publicId: String, quando: Instant)
}
