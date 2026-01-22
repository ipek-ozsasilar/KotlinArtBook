package com.ipekozsasilar.kotlinartbook

import android.content.Intent
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.ipekozsasilar.kotlinartbook.databinding.RecyclerRowBinding
//adapter Data ↔ View bağlama
//Elindeki artList datasını alır (RAM’deki liste)
// RecyclerView’nin ekranda göstereceği satır (row) View’larını üretir
// Her satıra doğru veriyi yazar (bind eder)
//1️⃣ ViewHolder sadece view tutar
//Tek bir satırın (row’un) View referanslarını tutan kutu. Her satırın layout’u: recycler_row.xml
//2️⃣ Adapter data ile view’ı bağlar
//3️⃣ RecyclerView sadece recycle + scroll yapar

//Peki Holder dışarıda da yazılabilir mi? Evet Ama genelde: “tek bir adapter’a özel” olduğu için
//dosya kalabalığını azaltmak için  okunabilirliği artırmak için adapter içinde tutulur.
//ArtHolder ıcı neden bos ArtHolder’ın asıl görevi “iş yapmak” değil,
//sadece satırın view referanslarını tutmak. Sen de onu zaten constructor’da yaptırmışsın
class ArtAdapter(val artList:ArrayList<Art>):RecyclerView.Adapter<ArtAdapter.ArtHolder>() {
    class ArtHolder(val binding:RecyclerRowBinding):RecyclerView.ViewHolder(binding.root){



    }

    //RecyclerView “ekranda göstereceğim satır (row) görünümünü bana üret” dediğinde çağrılır.
    //Yani satırın View’ını ilk kez burada oluşturuyorsun.
    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ArtHolder {
    val binding=RecyclerRowBinding.inflate(LayoutInflater.from(parent.context),parent,false)
    return ArtHolder(binding)
    }

    override fun getItemCount(): Int {
     return artList.size
    }

    //Satırın içine veriyi yazma (bind)
    override fun onBindViewHolder(holder: ArtHolder, position: Int) {
        holder.binding.recyclerViewTextView.text=artList.get(position).name
        //her itema tıklanınca ne olacagı
        holder.itemView.setOnClickListener{
            val intent=Intent(holder.itemView.context,ArtbookDetail::class.java)
            intent.putExtra("info","old")
            intent.putExtra("id",artList.get(position).id)
            holder.itemView.context.startActivity(intent)

        }
    }
}