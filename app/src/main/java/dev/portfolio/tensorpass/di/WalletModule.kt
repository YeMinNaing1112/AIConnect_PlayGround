package dev.portfolio.tensorpass.di

import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.android.components.ViewModelComponent
import dagger.hilt.android.scopes.ViewModelScoped
import dev.portfolio.tensorpass.data.wallet.DemoWalletRepository
import dev.portfolio.tensorpass.domain.wallet.WalletRepository

@Module
@InstallIn(ViewModelComponent::class)
abstract class WalletModule {
    @Binds
    @ViewModelScoped
    abstract fun walletRepository(demo: DemoWalletRepository): WalletRepository
}
