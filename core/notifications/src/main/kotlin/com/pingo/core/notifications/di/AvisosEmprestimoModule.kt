package com.pingo.core.notifications.di

import com.pingo.core.data.emprestimo.AgendadorDeAvisosDeEmprestimo
import com.pingo.core.notifications.WorkManagerAgendadorDeAvisosDeEmprestimo
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class AvisosEmprestimoModule {
    @Binds
    @Singleton
    abstract fun bindAgendadorDeAvisosDeEmprestimo(implementation: WorkManagerAgendadorDeAvisosDeEmprestimo): AgendadorDeAvisosDeEmprestimo
}
