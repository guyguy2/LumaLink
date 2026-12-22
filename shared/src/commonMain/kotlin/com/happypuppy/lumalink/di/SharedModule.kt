package com.happypuppy.lumalink.di

import com.happypuppy.lumalink.data.repository.PuzzleCatalogRepository
import com.happypuppy.lumalink.data.repository.ResourcePuzzleCatalogRepository
import com.happypuppy.lumalink.ui.viewmodels.LumaLinkViewModel
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module

val sharedModule = module {
    single<PuzzleCatalogRepository> { ResourcePuzzleCatalogRepository() }
    viewModel {
        LumaLinkViewModel(
            catalogRepository = get(),
            settingsRepository = get(),
            progressRepository = get(),
            soundEngine = get(),
        )
    }
}
