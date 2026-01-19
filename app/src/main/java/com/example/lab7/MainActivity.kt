package com.example.lab7

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.lab7.databinding.ActivityMainBinding
import com.example.lab7.databinding.ItemImageBinding
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

class MainActivity : AppCompatActivity() {
    private lateinit var binding: ActivityMainBinding
    private val adapter = ImageGridAdapter()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.recyclerView.layoutManager = GridLayoutManager(this, 3)
        binding.recyclerView.adapter = adapter
        binding.recyclerView.setHasFixedSize(true)

        val urls = (0..8).map { index ->
            "https://cti.ubm.ro/cmo/digits/img$index.jpg"
        }

        lifecycleScope.launch {
            val bitmaps = withContext(Dispatchers.IO) {
                coroutineScope {
                    urls.map { url ->
                        async { downloadBitmap(url) }
                    }.awaitAll()
                }
            }
            adapter.submit(bitmaps)
        }
    }

    private fun downloadBitmap(urlString: String): Bitmap? {
        val connection = (URL(urlString).openConnection() as HttpURLConnection)
        return try {
            connection.connectTimeout = 10_000
            connection.readTimeout = 10_000
            connection.doInput = true
            connection.connect()
            if (connection.responseCode != HttpURLConnection.HTTP_OK) {
                null
            } else {
                connection.inputStream.use { stream ->
                    BitmapFactory.decodeStream(stream)
                }
            }
        } catch (e: IOException) {
            null
        } finally {
            connection.disconnect()
        }
    }
}

private class ImageGridAdapter : RecyclerView.Adapter<ImageGridAdapter.ImageViewHolder>() {
    private val items = mutableListOf<Bitmap?>()

    fun submit(newItems: List<Bitmap?>) {
        items.clear()
        items.addAll(newItems)
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: android.view.ViewGroup, viewType: Int): ImageViewHolder {
        val binding = ItemImageBinding.inflate(android.view.LayoutInflater.from(parent.context), parent, false)
        return ImageViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ImageViewHolder, position: Int) {
        holder.bind(items[position])
    }

    override fun getItemCount(): Int = items.size

    class ImageViewHolder(private val binding: ItemImageBinding) : RecyclerView.ViewHolder(binding.root) {
        fun bind(bitmap: Bitmap?) {
            if (bitmap == null) {
                binding.image.setImageDrawable(ColorDrawable(Color.LTGRAY))
            } else {
                binding.image.setImageBitmap(bitmap)
            }
        }
    }
}
