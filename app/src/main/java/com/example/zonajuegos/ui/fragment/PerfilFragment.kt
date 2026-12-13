package com.example.zonajuegos.ui.fragment

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.Switch
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.fragment.app.Fragment
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.lifecycleScope
import com.example.zonajuegos.R
import com.example.zonajuegos.data.repository.BibliotecaDependencies
import com.example.zonajuegos.ui.BibliotecaViewModel
import com.example.zonajuegos.ui.LoginActivity
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/**
 * Fragmento de Perfil de Usuario y Ajustes de Cuenta (Fase 1 del Proyecto Final).
 * Permite visualizar y editar el nombre y la descripción del usuario en Firestore.
 */
class PerfilFragment : Fragment() {

    private lateinit var bibliotecaViewModel: BibliotecaViewModel
    private lateinit var tvAvatar: TextView
    private lateinit var tvNombre: TextView
    private lateinit var tvCorreo: TextView
    private lateinit var tvDescripcion: TextView
    private lateinit var tvTotalJuegos: TextView
    private lateinit var tvCompletados: TextView
    private lateinit var switchNotificaciones: Switch
    private lateinit var switchVibracion: Switch

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        return inflater.inflate(R.layout.activity_perfil, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        initViewModel()
        initViews(view)
        cargarDatosUsuario()
        cargarEstadisticas()
    }

    private fun initViewModel() {
        bibliotecaViewModel = ViewModelProvider(
            this,
            BibliotecaViewModel.Factory(BibliotecaDependencies.repository(requireContext().applicationContext))
        )[BibliotecaViewModel::class.java]
    }

    private fun initViews(view: View) {
        view.findViewById<Button>(R.id.btnVolverPerfil)?.visibility = View.GONE
        tvAvatar = view.findViewById(R.id.tvAvatarPerfil)
        tvNombre = view.findViewById(R.id.tvNombrePerfil)
        tvCorreo = view.findViewById(R.id.tvCorreoPerfil)
        tvDescripcion = view.findViewById(R.id.tvDescripcionPerfil)
        tvTotalJuegos = view.findViewById(R.id.tvPerfilTotalJuegos)
        tvCompletados = view.findViewById(R.id.tvPerfilCompletados)
        switchNotificaciones = view.findViewById(R.id.switchNotificaciones)
        switchVibracion = view.findViewById(R.id.switchVibracion)

        val prefs = requireContext().getSharedPreferences("ajustes_usuario", Context.MODE_PRIVATE)
        switchNotificaciones.isChecked = prefs.getBoolean("notificaciones", true)
        switchVibracion.isChecked = prefs.getBoolean("vibracion", true)

        switchNotificaciones.setOnCheckedChangeListener { _, isChecked ->
            prefs.edit().putBoolean("notificaciones", isChecked).apply()
            Toast.makeText(requireContext(), if (isChecked) "Notificaciones activadas" else "Notificaciones desactivadas", Toast.LENGTH_SHORT).show()
        }

        switchVibracion.setOnCheckedChangeListener { _, isChecked ->
            prefs.edit().putBoolean("vibracion", isChecked).apply()
            Toast.makeText(requireContext(), if (isChecked) "Vibración activada" else "Vibración desactivada", Toast.LENGTH_SHORT).show()
        }

        view.findViewById<Button>(R.id.btnEditarPerfil).setOnClickListener {
            mostrarDialogoEditarPerfil()
        }

        view.findViewById<Button>(R.id.btnCambiarCuentaPerfil).setOnClickListener {
            confirmarCambiarCuenta()
        }

        view.findViewById<Button>(R.id.btnCerrarSesionPerfil).setOnClickListener {
            confirmarCierreSesion()
        }

        view.findViewById<Button>(R.id.btnBorrarCuentaPerfil).setOnClickListener {
            confirmarBorrarCuenta()
        }
    }

    private fun cargarDatosUsuario() {
        val usuario = FirebaseAuth.getInstance().currentUser
        if (usuario == null) {
            volverAlLogin()
            return
        }

        val correo = usuario.email ?: "usuario@zonajuegos.com"
        tvCorreo.text = correo
        val inicial = correo.firstOrNull()?.uppercaseChar()?.toString() ?: "U"
        tvAvatar.text = inicial
        tvNombre.text = correo.substringBefore("@")
        tvDescripcion.text = "Jugador de ZonaJuegos"

        FirebaseFirestore.getInstance()
            .collection("usuarios")
            .document(usuario.uid)
            .get()
            .addOnSuccessListener { documento ->
                if (documento.exists()) {
                    val nombre = documento.getString("nombre")
                        ?.takeIf { it.isNotBlank() }
                        ?: correo.substringBefore("@")
                    val desc = documento.getString("descripcion")
                        ?.takeIf { it.isNotBlank() }
                        ?: "Jugador de ZonaJuegos"

                    tvNombre.text = nombre
                    tvDescripcion.text = desc
                    tvAvatar.text = nombre.firstOrNull()?.uppercaseChar()?.toString() ?: "U"
                }
            }
    }

    private fun mostrarDialogoEditarPerfil() {
        val contexto = requireContext()
        val layout = LinearLayout(contexto).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(40, 30, 40, 10)
        }

        val inputNombre = EditText(contexto).apply {
            hint = "Nombre de usuario"
            setText(tvNombre.text.toString())
            setTextColor(Color.WHITE)
            setHintTextColor(Color.GRAY)
        }

        val inputDesc = EditText(contexto).apply {
            hint = "Biografía o descripción"
            setText(tvDescripcion.text.toString())
            setTextColor(Color.WHITE)
            setHintTextColor(Color.GRAY)
        }

        layout.addView(inputNombre)
        layout.addView(inputDesc)

        AlertDialog.Builder(contexto)
            .setTitle("Editar perfil")
            .setView(layout)
            .setPositiveButton("Guardar") { _, _ ->
                val nuevoNombre = inputNombre.text.toString().trim()
                val nuevaDesc = inputDesc.text.toString().trim()

                val usuario = FirebaseAuth.getInstance().currentUser ?: return@setPositiveButton
                val actualizaciones = mapOf(
                    "nombre" to nuevoNombre,
                    "descripcion" to nuevaDesc
                )

                FirebaseFirestore.getInstance().collection("usuarios")
                    .document(usuario.uid)
                    .update(actualizaciones)
                    .addOnSuccessListener {
                        Toast.makeText(contexto, "Perfil actualizado con éxito", Toast.LENGTH_SHORT).show()
                        cargarDatosUsuario()
                    }
                    .addOnFailureListener {
                        Toast.makeText(contexto, "Error al actualizar el perfil", Toast.LENGTH_SHORT).show()
                    }
            }
            .setNegativeButton("Cancelar", null)
            .show()
    }

    private fun cargarEstadisticas() {
        viewLifecycleOwner.lifecycleScope.launch {
            try {
                val listaJuegos = bibliotecaViewModel.juegos.first()
                val total = listaJuegos.size
                val completados = listaJuegos.count { it.estado == "Completado" || it.estado == "Todos los logros conseguidos" }
                tvTotalJuegos.text = total.toString()
                tvCompletados.text = completados.toString()
            } catch (_: Exception) {
                tvTotalJuegos.text = "0"
                tvCompletados.text = "0"
            }
        }
    }

    private fun confirmarCambiarCuenta() {
        AlertDialog.Builder(requireContext())
            .setTitle("Cambiar de cuenta")
            .setMessage("¿Deseas cerrar la sesión actual para iniciar sesión con otra cuenta?")
            .setPositiveButton("Sí, cambiar") { _, _ ->
                FirebaseAuth.getInstance().signOut()
                volverAlLogin()
            }
            .setNegativeButton("Cancelar", null)
            .show()
    }

    private fun confirmarCierreSesion() {
        AlertDialog.Builder(requireContext())
            .setTitle("Cerrar sesión")
            .setMessage("¿Estás seguro de que deseas cerrar sesión de tu cuenta?")
            .setPositiveButton("Sí, salir") { _, _ ->
                FirebaseAuth.getInstance().signOut()
                volverAlLogin()
            }
            .setNegativeButton("Cancelar", null)
            .show()
    }

    private fun confirmarBorrarCuenta() {
        AlertDialog.Builder(requireContext())
            .setTitle("Borrar cuenta permanentemente")
            .setMessage("Esta acción eliminará tu perfil de Firestore y tu cuenta de usuario de forma irreversible. ¿Estás completamente seguro?")
            .setPositiveButton("Sí, borrar cuenta") { _, _ ->
                borrarCuentaDefinitiva()
            }
            .setNegativeButton("Cancelar", null)
            .show()
    }

    private fun borrarCuentaDefinitiva() {
        val usuario = FirebaseAuth.getInstance().currentUser ?: return
        val uid = usuario.uid

        FirebaseFirestore.getInstance().collection("usuarios").document(uid).delete()
            .addOnSuccessListener {
                usuario.delete().addOnCompleteListener { task ->
                    if (task.isSuccessful) {
                        Toast.makeText(requireContext(), "Cuenta eliminada correctamente.", Toast.LENGTH_LONG).show()
                        volverAlLogin()
                    } else {
                        Toast.makeText(requireContext(), "No se pudo eliminar la cuenta. Es posible que debas iniciar sesión de nuevo por seguridad.", Toast.LENGTH_LONG).show()
                    }
                }
            }
            .addOnFailureListener {
                Toast.makeText(requireContext(), "Error al eliminar el perfil en Firestore.", Toast.LENGTH_LONG).show()
            }
    }

    private fun volverAlLogin() {
        val intent = Intent(requireContext(), LoginActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_CLEAR_TASK
        }
        startActivity(intent)
        activity?.finish()
    }
}
