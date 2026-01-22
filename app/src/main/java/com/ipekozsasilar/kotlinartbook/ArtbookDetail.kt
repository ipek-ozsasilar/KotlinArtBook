package com.ipekozsasilar.kotlinartbook

import android.content.Intent
import android.content.pm.PackageManager
import android.database.sqlite.SQLiteDatabase
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.os.Build
import android.os.Bundle
import android.provider.MediaStore
import android.view.View
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.ActivityResultCallback
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.result.registerForActivityResult
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.core.text.set
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.transition.Visibility
import com.google.android.material.snackbar.Snackbar
import com.ipekozsasilar.kotlinartbook.databinding.ActivityArtbookDetailBinding
import java.io.ByteArrayOutputStream
import java.util.jar.Manifest
//Kullanıcı galeriden bir foto seçiyor (URI geliyor)
//Sen o URI’daki fotoğrafı okuyup byte[] yapıyorsun
//O byte[]’ı SQLite’a BLOB olarak kaydediyorsun

class ArtbookDetail : AppCompatActivity() {
    private lateinit var binding: ActivityArtbookDetailBinding
    //ActivityResultLauncher Android’in “başka bir ekrana/işleme git,
    //sonucu geri gelince bana haber ver” mekanizmasının modern hali.
    private lateinit var activityResultLauncher: ActivityResultLauncher<Intent>
    private lateinit var permissionResultLauncher: ActivityResultLauncher<String>
    private lateinit var database:SQLiteDatabase
    //Galeriden gelen şey çoğu zaman “dosya yolu” değil, Uri Android artık “file path” vermeyi
    //sevmiyor (scoped storage). Genelde gelen şey: content://... gibi bir Content URI Bu URI:
    //“Dosyanın kendisi” değil “ContentResolver ile erişebileceğin bir handle/adres”
    //UI’da göstermek için Bitmap çok pratik ImageView’a şunu direkt basabilirsin: setImageBitmap(bitmap)
    //db ye kaydetmeden bı prevıew oldugu ıcın resme en uygun gosterme bıcımı bıtmap db ye kaydederken
    //byte a donustururuz dırekt fotoyu oldugu gıbı tutmak malıyetlı o nedenle bıtmap tuttuk
    var selectedBitmap:Bitmap?=null
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        binding = ActivityArtbookDetailBinding.inflate(layoutInflater)
        val view = binding.root
        setContentView(view)
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }
        database= this.openOrCreateDatabase("Arts", MODE_PRIVATE,null)

        registerLauncher()

        val intent=intent
        val info=intent.getStringExtra("info")
        //yeni sanat eserini eklcekse bu ıslemlerı yap eskı sanat eserıne donmek ıstıyosa su ıslemlerı yap
        if (info.equals("new")){
            binding.artNameText.setText("")
            binding.artistNameText.setText("")
            binding.yearText.setText("")
            binding.saveButton.visibility= View.VISIBLE
            binding.imageView.setImageResource(R.drawable.select_image)

        }else{
            binding.saveButton.visibility= View.INVISIBLE
            val selectedId=intent.getIntExtra("id",1)
            val cursor = database.rawQuery("SELECT * FROM arts WHERE id= ?", arrayOf(selectedId.toString()))
            val artId=cursor.getColumnIndex("artName")
            val artistId=cursor.getColumnIndex("artistName")
            val yearId=cursor.getColumnIndex("artYear")
            val imageId=cursor.getColumnIndex("image")

            while (cursor.moveToNext()){
                binding.artNameText.setText(cursor.getString(artId))
                binding.artistNameText.setText(cursor.getString(artistId))
                binding.yearText.setText(cursor.getString(yearId))
                //Kaydederken: Galeriden URI geldi → onu okudun → Bitmap yaptın → küçülttün
                //→ ByteArray yaptın → SQLite’a BLOB olarak yazdın.
                //byte array olarak kaydetmıstım sımdı bunu ımage vıewa koyabılmem ıcın bıtmape cevırmem gerekıyor
                //Bu sütun DB’de BLOB tipinde ve Android bunu sana ByteArray (ByteArray) olarak veriyor.
                val byteArrayImage= cursor.getBlob(imageId)
                //Bu byte dizisini tekrar Bitmap’e çeviriyor.
                val bitmap = BitmapFactory.decodeByteArray(byteArrayImage,0,byteArrayImage.size)
                binding.imageView.setImageBitmap(bitmap)

            }
            //Android’de kural: Cursor işin bitince kapatılır. kaynak sızıntısını falan engeller
            cursor.close()


        }






    }
    //Bu fonksiyonun yaptığı şey: seçtiğin fotoğrafı orijinal boyutundan daha küçük bir Bitmap’e çevirip
    //geri döndürmek. Android’de buna niye ihtiyaç var? Çünkü galeri fotoğrafları çoğu zaman çok büyük
    //(ör. 4000×3000). Sen bunu: direkt ImageView’a basarsan → RAM şişer, UI kasabilir direkt SQLite’a
    //BLOB olarak kaydedersen → DB şişer, kayıt/okuma yavaşlar, uygulama ağırlaşır Bu yüzden “kaydetmeden
    //önce küçült” yapıyorsun. Resmin mevcut genişlik/yüksekliğini alıyor. bitmapRatio = en/boy oranı.
    //1’den büyükse geniş (landscape) 1’den küçükse uzun (portrait)
    //Amaç resmi yamultmadan küçültmek oranı koruyarak
    private fun makeSmallerBitmap(image:Bitmap, maximumSize:Int): Bitmap{
        var imageWidth=image.width
        var imageHeight=image.height
        var bitmapRatio:Double=imageWidth.toDouble()/imageHeight.toDouble()
        if (bitmapRatio>1){
            //landscape
            //“Genişliği maximumSize yap” Yüksekliği oranı bozmadan hesapla (oran bozulmaz → resim yamulmaz)
            imageWidth=maximumSize
            var scaledHeight=imageWidth/bitmapRatio
            imageHeight=scaledHeight.toInt()

        }else{
            //portrait
            imageHeight=maximumSize
            var scaledWidht=imageHeight/bitmapRatio
            imageWidth=scaledWidht.toInt()

        }
        //Bu şunu yapar: Elindeki orijinal image bitmap’ini alır Yeni hesapladığın imageWidth ve imageHeight boyutlarında
        //yeni bir bitmap üretir onu geri döndürür yanı kucultulmus yenı bıtmap
        return Bitmap.createScaledBitmap(image,imageWidth,imageHeight,true)
    }


    fun SaveButtonClick(view: View){
        //sqlite saved işlemlerini yapıyoruz
        //Yerel verıtabanına yanı telefonda saklanan verıtabanına buyuk gorsel vs kaydetmek telefonu
        //sısırmek cok dogru bır durum degıl ondan dolayı cloud verıtabanına kaydederız genelde ama suan
        //yerel verıtabanına kaydedecegımız ıcın gorsel kucultup oyle kaydetmemız daha performanslı

        val artNameValue=binding.artNameText.text.toString()
        val artistNameValue=binding.artistNameText.text.toString()
        val artYearValue=binding.yearText.text.toString()

        if (selectedBitmap!=null){
            val smallBitmap=makeSmallerBitmap(selectedBitmap!!,300)
            //Byte dizisi olusturmak ıcın kullandıgımız yardımcı sınıf sqlitea gorsel png vs olarak
            //kkaydedemıyoruz 0 ve 1 lere yanı byte dızısıne cevırmemız gerektıgı ıcın bu ıslemı yapıyoruz
            val outputStream=ByteArrayOutputStream()
            smallBitmap.compress(Bitmap.CompressFormat.PNG, 50,outputStream)
            val byteArray=outputStream.toByteArray()

            try {

                database.execSQL("CREATE TABLE IF NOT EXISTS arts (id INTEGER PRIMARY KEY,artName VARCHAR,artistName VARCHAR,artYear VARCHAR, image BLOB)")
                val sqlString="INSERT INTO arts (artName, artistName, artYear, image) VALUES (?,?,?,?)"
                val statement=database.compileStatement(sqlString)
                //Bu degerlerı bu soru ısaretlerı ıle baglıyoruz
                statement.bindString(1,artNameValue)
                statement.bindString(2,artistNameValue)
                statement.bindString(3,artYearValue)
                statement.bindBlob(4,byteArray)
                statement.execute()

            }catch (e: Exception){
                e.printStackTrace()

            }

            val intent =Intent(this@ArtbookDetail,MainActivity::class.java)
            //bundan once acık olan butun aktıvıtelerı kapatır
            intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP)
            startActivity(intent)


        }

    }

    //Bu kod bloğu “galeriye girmeden önce izin var mı kontrol et;
    //yoksa izin iste; gerekiyorsa açıklama göster; izin varsa galeriyi aç” akışını kuruyor.
    fun SelectImage(view: View){

        // Android sürümüne göre doğru izni seçelim
        //yani android 33 ve sonrası ıse (suan benım 16)
        val permission = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            android.Manifest.permission.READ_MEDIA_IMAGES
        } else {
            android.Manifest.permission.READ_EXTERNAL_STORAGE
        }

        //Galeri izni isteyecegız önce manifeste koyduk sımdı de acık acık ızın ıstıyoruz
        //İzin verilmemişse yapılacaklar
        //checkSelfPermission şunu sorar: “Bu uygulama şu permission’a şu an sahip mi?”
        if(ContextCompat.checkSelfPermission(this,permission)!= PackageManager.PERMISSION_GRANTED){
            //Bu eger true donerse rasyoneli gosterdıkten sonra tekrar izin isteyeceğiz
            //“Kullanıcı daha önce bu izni reddetti mi ve ben şimdi tekrar istiyorsam,
            //önce bir açıklama göstermem mantıklı mı?”
            if (ActivityCompat.shouldShowRequestPermissionRationale(this,permission)){
                //rationale
                //LENGTH_INDEFINITE  belirsiz süre gösterilecek yani kullanıcı tuşa basana kada gosterılecek
                //onclick listener yanı tıklayınca ızın ısteyecegız
                Snackbar.make(
                    view,
                    "Permission needed for gallery",
                    Snackbar.LENGTH_INDEFINITE
                ).setAction("Give Permission", View.OnClickListener {
                    // 🔹 Burada gerçekten izni iste
                    permissionResultLauncher.launch(permission)
                }).show()


            }else{
                //request permission
                permissionResultLauncher.launch(permission)


            }
        }
        //izin verildiyse galeriye gidilecek
        else{
            //action pick yanı gidip bir yerden veri alacagımızı soyluyoruz, ikinciparametrede nerden alacagımızı galerı dıyecegoz
            //Secılen gorselın galerıde nerde kayıt oldugunu buluyoruz ve bu degıskene atıyoruz
            val intentToGallery=Intent(Intent.ACTION_PICK,MediaStore.Images.Media.EXTERNAL_CONTENT_URI)
            activityResultLauncher.launch(intentToGallery)




        }

    }

    private fun registerLauncher(){
        activityResultLauncher=registerForActivityResult(ActivityResultContracts.StartActivityForResult(),
            ActivityResultCallback { result ->
                if (result.resultCode== RESULT_OK){
                    val intentResult=result.data
                    if (intentResult!=null){
                        val imageUrl= intentResult.data
                        //binding.imageView.setImageURI(imageUrl)
                        //bitmape donusturduk ımage 'ı sqlite a kaydedecegımız ıcın
                    if (imageUrl!=null){

                        try {
                            if (Build.VERSION.SDK_INT >= 28){
                                val source=ImageDecoder.createSource(this@ArtbookDetail.contentResolver, imageUrl)
                                selectedBitmap=ImageDecoder.decodeBitmap(source)
                                binding.imageView.setImageBitmap(selectedBitmap)

                            }else{
                                selectedBitmap=MediaStore.Images.Media.getBitmap(contentResolver,imageUrl)
                                binding.imageView.setImageBitmap(selectedBitmap)
                            }

                        }catch (e : Exception){
                            e.printStackTrace()

                        }
                    }
                    }
                }
            })


        permissionResultLauncher=registerForActivityResult(ActivityResultContracts.RequestPermission()){ result ->
            if (result){
                //permission granted
                val intentToGallery=Intent(Intent.ACTION_PICK,MediaStore.Images.Media.EXTERNAL_CONTENT_URI)
                activityResultLauncher.launch(intentToGallery)
            }else{
                //permission denied
                Toast.makeText(this@ArtbookDetail,"permission needed !!",Toast.LENGTH_LONG).show()
            }

        }

    }

    //Sen (App A) → Android OS’ye istek gönderiyorsun Android OS → “Bu isteği kim karşılayabilir?” diye bakıyor
    //Galeri uygulaması (App B) bulunuyor Android OS, Galeri’yi açıyor Kullanıcı foto seçiyor
    //Android OS, sonucu tekrar sana getiriyor 📌 Yani: App A ↔ App B doğrudan konuşmaz
    //Her şey Android OS üzerinden olur Peki seçilen foto nasıl veriliyor? ❌ Dosya yolu verilmez
    //❌ Gerçek file paylaşılmaz ✅ URI verilir URI (Android’de): “Bu içeriğe erişmek için bir anahtar”
    //Dosyanın kendisi değil Yetki kontrollü bir referans content://media/external/images/media/12345
    //Bu şunu demek: “MediaStore isimli sistem servisinde, images koleksiyonundaki, id’si 12345
    //olan içeriğe erişim iznin var.”URI: Galeri uygulamasının ContentProvider’ına aittir
    //Ama Android OS bu URI için sana geçici okuma izni verir ContentProvider nedir? (çok önemli)
    //Android’de uygulamalar arası veri paylaşmanın tek güvenli yolu. Galeri şunu der: “Benim
    // dosyalarıma direkt giremezsin ama istersen benim kapımdan gir.” O kapı = ContentProvider
}