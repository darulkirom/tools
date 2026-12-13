package com.tools.core.fileaccess

import com.tools.domain.repository.FileAccessRepository
import com.tools.domain.repository.ShizukuRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

@Module
@InstallIn(SingletonComponent::class)
internal abstract class FileAccessModule {
    @Binds
    abstract fun bindFileAccessRepository(impl: FileAccessRepositoryImpl): FileAccessRepository

    @Binds
    abstract fun bindShizukuRepository(impl: ShizukuController): ShizukuRepository
}
