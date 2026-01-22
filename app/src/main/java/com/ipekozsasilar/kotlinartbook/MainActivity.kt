package com.ipekozsasilar.kotlinartbook

import android.content.Intent
import android.os.Bundle
import android.view.Menu
import android.view.MenuItem
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.recyclerview.widget.LinearLayoutManager
import com.ipekozsasilar.kotlinartbook.databinding.ActivityMainBinding

//Activityde , XML’de tanımlanan elemanlara “davranış” (click, veri çekme, sayfa açma) kazandırırsın.
class MainActivity : AppCompatActivity() {
    private lateinit var binding: ActivityMainBinding
    private lateinit var artList: ArrayList<Art>
    private lateinit var artAdapter: ArtAdapter
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        binding = ActivityMainBinding.inflate(layoutInflater)
        val view = binding.root
        setSupportActionBar(binding.toolbar)
        setContentView(view)
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        //initiliaze
        artList=ArrayList<Art>()
        artAdapter= ArtAdapter((artList))
        binding.recyclerView.layoutManager=LinearLayoutManager(this)
        binding.recyclerView.adapter=artAdapter


        try {
            val database=openOrCreateDatabase("Arts", MODE_PRIVATE,null)
            val cursor=database.rawQuery("SELECT * FROM Arts",null)
            val artNameIndex=cursor.getColumnIndex("artName")
            val idIndex=cursor.getColumnIndex("id")

            while (cursor.moveToNext()){
                val name=cursor.getString(artNameIndex)
                val id=cursor.getInt(idIndex)
                val artInstance=Art(name,id)

                //olusturdugum artları lısteye eklıyorum
                artList.add(artInstance)

            }
            //Art adaptere haber ver vrı setımız degıstı
            //Adapter, senin gösterdiğin liste (artList) değişti. RecyclerView’ı yeniden çiz.
            artAdapter.notifyDataSetChanged()
            cursor.close()


        }catch (e: Exception){
            e.printStackTrace()
        }
    }

    //Bu kısım MainActivity’ye üstte görünen menüyü (Toolbar/3 nokta menüsü) ekliyor ve tıklanınca ne olacağını belirliyor.
    //Android’de menü “ayrı bir ekran” değil; Activity’nin UI’sinin bir parçası.
    //Sen onCreateOptionsMenu ve onOptionsItemSelected’i MainActivity içinde override ettin. Bu demek oluyor ki, o menü sadece
    //MainActivity’nin üst kısmında (toolbar/overflow kısmında) gözükür. Başka bir Activity’de aynı menüyü göstermek istersen,
    //o Activity’de de aynı override’ı yapman gerekir. Menü hangi Activity’ye bağlıysa orada açılır.

    //Android’de menüler (options menu / overflow menu), ekranın (Activity’nin) bir parçası olarak çalışır.
    //Yani menü hangi activity’ye bağlıysa, onun içinde tanımlanır
    //bu ıkı fonksıyonu overrıde etmemız gerekıyor menu ıcın menu olusturulunca yazılacak kodlar
    //Android OS, Activity açılırken toolbar’da menü çizilecekse bu fonksiyonu çağırır.
    //menü bir View layout’u değil, Android’in menu resource dediği ayrı bir kaynak türü.
    //✅ Ve Android bu kaynakları farklı cihazlara/dillere/ekran boyutlarına göre otomatik seçebilsin diye ayrı tutuyor.
    //Yani activity_main.xml içine: <Button .../> gibi koyabileceğin bir şey değil.
    //Çünkü o üst menü: ActionBar/Toolbar sisteminin bir parçası Android framework tarafından yönetiliyor
    //“MenuItem” denen özel bir yapı kullanıyor Dolayısıyla Android diyor ki: “Menü öğelerini res/menu altında
    //tanımla, ben toolbar’a bağlarım.” menu ≠ view layout Menü, View gibi değil; ActionBar sistemine ait.

    override fun onCreateOptionsMenu(menu: Menu?): Boolean {
        //inflater cagıracagız xml ve kodu birbırıne baglamamz gereken bır durum oldugunda inflater kullanıyoduk
        menuInflater.inflate(R.menu.art_menu,menu)
        return super.onCreateOptionsMenu(menu)
    }

    //menuye tıklanınca yapılacak seyler
    //Bu da şunu yapar: Kullanıcı toolbar’daki menüye tıklar.Android bu tıklamayı UI thread’de yakalar ve bu callback’i çağırır.
    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        //benim istediğim elemana tıklanmıs demektır
        if (item.itemId==R.id.addArtItem){
            var intent=Intent(this@MainActivity,ArtbookDetail::class.java)
            intent.putExtra("info","new")
            startActivity(intent)
        }
        return super.onOptionsItemSelected(item)
    }
}