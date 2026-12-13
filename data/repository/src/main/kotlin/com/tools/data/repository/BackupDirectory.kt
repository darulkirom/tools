package com.tools.data.repository

import javax.inject.Qualifier

/** Folder penyimpanan internal untuk file backup. */
@Qualifier
@Retention(AnnotationRetention.RUNTIME)
annotation class BackupDirectory
