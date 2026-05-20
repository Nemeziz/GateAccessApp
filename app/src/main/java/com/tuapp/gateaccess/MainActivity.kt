package com.tuapp.gateaccess
import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.widget.*
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
class MainActivity : AppCompatActivity() {
    private lateinit var prefs: CidPrefs
    private lateinit var adapter: ArrayAdapter<String>
    private val numbers = mutableListOf<String>()
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)
        prefs = CidPrefs(this)
        val listView = findViewById<ListView>(R.id.listNumbers)
        adapter = ArrayAdapter(this, android.R.layout.simple_list_item_1, numbers)
        listView.adapter = adapter
        listView.setOnItemLongClickListener { _, _, pos, _ ->
            val n = numbers[pos]
            AlertDialog.Builder(this).setTitle("Eliminar nÃºmero").setMessage("Â¿Quitar $n?")
                .setPositiveButton("Eliminar") { _, _ -> prefs.removeNumber(n); refreshList() }
                .setNegativeButton("Cancelar", null).show(); true
        }
        findViewById<Button>(R.id.btnAdd).setOnClickListener { showAddDialog() }
        findViewById<Button>(R.id.btnPermissions).setOnClickListener { checkAndRequestPermissions() }
        refreshList(); updatePermissionsStatus()
    }
    override fun onResume() { super.onResume(); updatePermissionsStatus() }
    private fun refreshList() { numbers.clear(); numbers.addAll(prefs.getNumbers().sorted()); adapter.notifyDataSetChanged() }
    private fun showAddDialog() {
        val input = EditText(this).apply { hint = "Ej: 8112345678"; inputType = android.text.InputType.TYPE_CLASS_PHONE; setPadding(48,32,48,32) }
        AlertDialog.Builder(this).setTitle("Agregar nÃºmero").setView(input)
            .setPositiveButton("Agregar") { _, _ ->
                val n = input.text.toString().trim()
                if (n.isNotEmpty()) { prefs.addNumber(n); refreshList(); Toast.makeText(this, "Agregado", Toast.LENGTH_SHORT).show() }
            }.setNegativeButton("Cancelar", null).show()
    }
    private fun checkAndRequestPermissions() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.READ_PHONE_STATE) != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this, arrayOf(Manifest.permission.READ_PHONE_STATE), 100); return
        }
        if (!Settings.canDrawOverlays(this)) {
            AlertDialog.Builder(this).setTitle("Permiso overlay")
                .setMessage("Activa 'Aparecer encima de otras apps' para Gate Access.")
                .setPositiveButton("Abrir") { _, _ -> startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName"))) }
                .setNegativeButton("Cancelar", null).show(); return
        }
        Toast.makeText(this, "Todos los permisos activos", Toast.LENGTH_SHORT).show()
        updatePermissionsStatus()
    }
    private fun updatePermissionsStatus() {
        val phoneOk = ContextCompat.checkSelfPermission(this, Manifest.permission.READ_PHONE_STATE) == PackageManager.PERMISSION_GRANTED
        val overlayOk = Settings.canDrawOverlays(this)
        val tv = findViewById<TextView>(R.id.tvPermissionsStatus)
        tv.text = "${if (phoneOk) "âœ“" else "âœ—"} Leer estado de llamadas\n${if (overlayOk) "âœ“" else "âœ—"} Ventana flotante"
        tv.setTextColor(ContextCompat.getColor(this, if (phoneOk && overlayOk) android.R.color.holo_green_dark else android.R.color.holo_orange_dark))
    }
    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == 100) checkAndRequestPermissions()
    }
}
