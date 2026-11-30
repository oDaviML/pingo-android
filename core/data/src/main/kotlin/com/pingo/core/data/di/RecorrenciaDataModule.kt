package com.pingo.core.data.di

import com.pingo.core.data.RecorrenciaRepository
import com.pingo.core.data.impl.RecorrenciaRepositoryImpl
import com.pingo.core.data.impl.RecorrenciasProjectionImpl
import com.pingo.core.data.projecao.RecorrenciasProjection
import com.pingo.core.data.recorrencia.ReconciliadorDeRecorrenciaCaptura
import com.pingo.core.data.recorrencia.ReconciliadorDeRecorrenciaCapturaImpl
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class RecorrenciaDataModule {
    @Binds
    @Singleton
    abstract fun bindRecorrenciaRepository(implementation: RecorrenciaRepositoryImpl): RecorrenciaRepository

    @Binds
    @Singleton
    abstract fun bindRecorrenciasProjection(implementation: RecorrenciasProjectionImpl): RecorrenciasProjection

    @Binds
    @Singleton
    abstract fun bindReconciliadorDeRecorrenciaCaptura(
        implementation: ReconciliadorDeRecorrenciaCapturaImpl,
    ): ReconciliadorDeRecorrenciaCaptura
}
