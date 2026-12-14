package com.tools.app.updater

import android.app.Application
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.tools.app.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest
import java.text.DateFormat
import java.util.Date

data class UpdateUiState(
    val checking:Boolean=false,val downloading:Boolean=false,val version:String?=null,
    val notes:String="",val message:String="Belum diperiksa.",
)
class UpdateViewModel(app:Application):AndroidViewModel(app){
    private val prefs=app.getSharedPreferences("release_updates",0)
    private val mutable=MutableStateFlow(saved())
    val state=mutable.asStateFlow()
    private fun saved()=UpdateUiState(
        version=prefs.getString("latest_tag",null)?.takeIf{newer(it,BuildConfig.VERSION_NAME)},
        notes=prefs.getString("latest_release_body","").orEmpty(),
        message=prefs.getLong("last_checked_at",0L).let{if(it==0L)"Belum diperiksa." else "Terakhir diperiksa: "+DateFormat.getDateTimeInstance().format(Date(it))}
    )
    fun refresh(){mutable.value=saved()}
    fun check(){
        if(mutable.value.checking)return
        mutable.value=mutable.value.copy(checking=true,message="Memeriksa GitHub Releases…")
        viewModelScope.launch{
            try{
                val state=withContext(Dispatchers.IO){checkLatest()}
                mutable.value=state
            }catch(e:Exception){mutable.value=mutable.value.copy(checking=false,message=e.message?: "Pemeriksaan gagal.")}
        }
    }
    private fun checkLatest():UpdateUiState{
        val c=URL(API).openConnection() as HttpURLConnection
        try{
            c.connectTimeout=15000;c.readTimeout=15000;c.setRequestProperty("Accept","application/vnd.github+json");c.setRequestProperty("User-Agent","Tools-Android-Updater")
            check(c.responseCode in 200..299){"GitHub mengembalikan HTTP ${c.responseCode}."}
            val release=JSONObject(c.inputStream.bufferedReader().use{it.readText()})
            check(!release.optBoolean("draft",true)&&!release.optBoolean("prerelease",true)){"Belum ada rilis stabil."}
            val tag=release.optString("tag_name").removePrefix("v")
            prefs.edit().putLong("last_checked_at",System.currentTimeMillis()).apply()
            if(!newer(tag,BuildConfig.VERSION_NAME))return UpdateUiState(message="Aplikasi sudah versi terbaru (${BuildConfig.VERSION_NAME}).")
            val assets=release.getJSONArray("assets")
            val list=(0 until assets.length()).map{assets.getJSONObject(it)}
            val apk=list.firstOrNull{it.optString("name").matches(Regex("""Tools-.+\.apk"""))}?:error("APK tidak ditemukan.")
            val sum=list.firstOrNull{it.optString("name").endsWith(".apk.sha256")}?:error("Checksum SHA-256 tidak tersedia.")
            prefs.edit().putString("latest_tag",tag).putString("latest_apk_url",apk.getString("browser_download_url"))
                .putString("latest_checksum_url",sum.getString("browser_download_url")).putString("latest_release_body",release.optString("body"))
                .putString("latest_release_url",release.optString("html_url")).apply()
            if(prefs.getString("last_notified_tag",null)!=tag){
                val sent=UpdateNotifications.showAvailable(getApplication(),tag,release.optString("html_url"))
                if(sent)prefs.edit().putString("last_notified_tag",tag).apply()
            }
            return UpdateUiState(version=tag,notes=release.optString("body"),message="Versi $tag tersedia.")
        }finally{c.disconnect()}
    }
    fun download(){
        if(mutable.value.downloading)return
        viewModelScope.launch{
            mutable.value=mutable.value.copy(downloading=true,message="Mengunduh dan memverifikasi APK…")
            try{
                val file=withContext(Dispatchers.IO){downloadVerify()}
                mutable.value=mutable.value.copy(downloading=false,message="APK lolos verifikasi.")
                install(file)
            }catch(e:Exception){mutable.value=mutable.value.copy(downloading=false,message=e.message?: "Gagal mengunduh pembaruan.")}
        }
    }
    private fun downloadVerify():File{
        val apkUrl=prefs.getString("latest_apk_url",null)?:error("Periksa pembaruan terlebih dahulu.")
        val sumUrl=prefs.getString("latest_checksum_url",null)?:error("Checksum rilis tidak tersedia.")
        check(apkUrl.startsWith("https://github.com/")||apkUrl.startsWith("https://objects.githubusercontent.com/")){"Host APK tidak diizinkan."}
        check(sumUrl.startsWith("https://github.com/")||sumUrl.startsWith("https://objects.githubusercontent.com/")){"Host checksum tidak diizinkan."}
        val checksum=fetch(sumUrl,8192).trim().split(Regex("\\s+")).first().lowercase()
        check(checksum.matches(Regex("[a-f0-9]{64}"))){"Format checksum tidak valid."}
        val dir=File(getApplication<Application>().cacheDir,"updates").apply{mkdirs()}
        val file=File(dir,"Tools-update.apk")
        val c=URL(apkUrl).openConnection() as HttpURLConnection
        try{
            c.connectTimeout=20000;c.readTimeout=30000
            check(c.responseCode in 200..299){"Unduhan gagal: HTTP ${c.responseCode}."}
            check(c.contentLengthLong in 1..MAX_APK){"Ukuran APK tidak valid atau melebihi 250 MB."}
            c.inputStream.use{input->file.outputStream().use{out->
                val b=ByteArray(8192);var total=0L
                while(true){val n=input.read(b);if(n<0)break;total+=n;check(total<=MAX_APK){"APK melebihi batas 250 MB."};out.write(b,0,n)}
            }}
        }finally{c.disconnect()}
        val actual=file.inputStream().use{input->val d=MessageDigest.getInstance("SHA-256");val b=ByteArray(8192);while(true){val n=input.read(b);if(n<0)break;d.update(b,0,n)};d.digest().hex()}
        check(actual==checksum){"Checksum SHA-256 tidak cocok. APK ditolak."}
        verifySigner(file)
        return file
    }
    private fun fetch(url:String,limit:Int):String{
        val c=URL(url).openConnection() as HttpURLConnection
        try{c.connectTimeout=15000;c.readTimeout=15000;check(c.responseCode in 200..299){"Gagal mengunduh checksum."};val b=c.inputStream.use{input->val out=java.io.ByteArrayOutputStream();val buffer=ByteArray(1024);var total=0;while(true){val n=input.read(buffer);if(n<0)break;total+=n;check(total<=limit){"Checksum terlalu besar."};out.write(buffer,0,n)};out.toByteArray()};return b.toString(Charsets.UTF_8)}finally{c.disconnect()}
    }
    @Suppress("DEPRECATION")
    private fun verifySigner(file:File){
        val pm=getApplication<Application>().packageManager
        val flag=PackageManager.GET_SIGNING_CERTIFICATES
        val archive=(if(Build.VERSION.SDK_INT>=33)pm.getPackageArchiveInfo(file.path,PackageManager.PackageInfoFlags.of(flag.toLong())) else pm.getPackageArchiveInfo(file.path,flag))
            ?:error("APK tidak valid.")
        check(archive.packageName==BuildConfig.APPLICATION_ID){"Package ID APK tidak cocok."}
        val installed=if(Build.VERSION.SDK_INT>=33)pm.getPackageInfo(BuildConfig.APPLICATION_ID,PackageManager.PackageInfoFlags.of(flag.toLong())) else pm.getPackageInfo(BuildConfig.APPLICATION_ID,flag)
        val expected=installed.signingInfo?.apkContentsSigners?.map{it.toByteArray().sha256()}?.toSet().orEmpty()
        val actual=archive.signingInfo?.apkContentsSigners?.map{it.toByteArray().sha256()}?.toSet().orEmpty()
        check(expected.isNotEmpty()&&expected==actual){"Sertifikat APK berbeda dari aplikasi terpasang. Update dibatalkan."}
    }
    private fun install(file:File){
        val app=getApplication<Application>()
        if(Build.VERSION.SDK_INT>=26&&!app.packageManager.canRequestPackageInstalls()){
            app.startActivity(Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,Uri.parse("package:${app.packageName}")).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            mutable.value=mutable.value.copy(message="Izinkan pemasangan aplikasi dari sumber ini, lalu kembali dan tekan Unduh dan pasang lagi.")
            return
        }
        val uri=FileProvider.getUriForFile(app,"${app.packageName}.updates",file)
        app.startActivity(Intent(Intent.ACTION_INSTALL_PACKAGE).setDataAndType(uri,"application/vnd.android.package-archive")
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_GRANT_READ_URI_PERMISSION))
    }
    private fun newer(a:String,b:String):Boolean{
        val x=a.substringBefore('-').split('.').map{it.toIntOrNull()?:0};val y=b.substringBefore('-').split('.').map{it.toIntOrNull()?:0}
        for(i in 0 until maxOf(x.size,y.size)){val d=(x.getOrNull(i)?:0)-(y.getOrNull(i)?:0);if(d!=0)return d>0};return false
    }
    private fun ByteArray.sha256()=MessageDigest.getInstance("SHA-256").digest(this).hex()
    private fun ByteArray.hex()=joinToString(""){"%02x".format(it)}
    companion object{private const val API="https://api.github.com/repos/darulkirom/tools/releases/latest";private const val MAX_APK=250L*1024*1024}
}
