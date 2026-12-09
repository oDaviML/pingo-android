package com.pingo.core.data.di

import com.pingo.core.data.EmprestimoRepository
import com.pingo.core.data.emprestimo.AgendadorDeAvisosDeEmprestimo
import com.pingo.core.data.impl.EmprestimoProjecoesImpl
import com.pingo.core.data.impl.EmprestimoRepositoryImpl
import com.pingo.core.data.projecao.EmprestimoProjecoes
import dagger.Binds
import dagger.BindsOptionalOf
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class EmprestimoDataModule {
    @Binds
    @Singleton
    abstract fun bindEmprestimoRepository(implementation: EmprestimoRepositoryImpl): EmprestimoRepository

    @Binds
    @Singleton
    abstract fun bindEmprestimoProjecoes(implementation: EmprestimoProjecoesImpl): EmprestimoProjecoes

    @BindsOptionalOf
    abstract fun optionalAgendadorDeAvisosDeEmprestimo(): AgendadorDeAvisosDeEmprestimo
}
