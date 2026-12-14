package com.tools.app.updater

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UpdateScreen(
    onBack: () -> Unit,
    installDownloadedOnOpen: Boolean = false,
    model: UpdateViewModel = viewModel(),
) {
    val s by model.state.collectAsState()
    LaunchedEffect(installDownloadedOnOpen, s.downloaded) {
        if (installDownloadedOnOpen && s.downloaded) model.installDownloaded()
    }
    Scaffold(topBar={TopAppBar(title={Text("Pembaruan aplikasi")},navigationIcon={IconButton(onClick=onBack){Icon(Icons.AutoMirrored.Filled.ArrowBack,"Kembali")}})}){pad->
        Column(Modifier.fillMaxSize().padding(pad).verticalScroll(rememberScrollState()).padding(20.dp),verticalArrangement=Arrangement.spacedBy(16.dp)){
            Surface(Modifier.fillMaxWidth(),shape=MaterialTheme.shapes.extraLarge,color=MaterialTheme.colorScheme.surfaceContainerLow){
                Column(Modifier.padding(20.dp),verticalArrangement=Arrangement.spacedBy(8.dp)){
                    Text("Versi terpasang",style=MaterialTheme.typography.labelLarge)
                    Text(com.tools.app.BuildConfig.VERSION_NAME,style=MaterialTheme.typography.headlineMedium)
                    Text(s.version?.let{"Versi baru tersedia: $it"}?:"Tidak ada pembaruan baru yang diketahui.",style=MaterialTheme.typography.titleMedium)
                    Text(s.message,style=MaterialTheme.typography.bodyMedium)
                }
            }
            if(s.checking||s.downloading)LinearProgressIndicator(Modifier.fillMaxWidth())
            Button(onClick=model::check,enabled=!s.checking&&!s.downloading,modifier=Modifier.fillMaxWidth()){Text(if(s.checking)"Memeriksa…" else "Periksa pembaruan")}
            if(s.version!=null){
                if(s.notes.isNotBlank()){Text("Catatan rilis",style=MaterialTheme.typography.titleMedium);Text(s.notes)}
                Button(onClick=model::download,enabled=!s.downloading&&!s.checking,modifier=Modifier.fillMaxWidth()){Text(when{ s.downloading -> "Mengunduh…"; s.downloaded -> "Pasang pembaruan"; else -> "Unduh dan pasang" })}
            }
            OutlinedButton(onClick=onBack,modifier=Modifier.fillMaxWidth()){Text("Tutup")}
        }
    }
}
