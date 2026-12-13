
package com.example.zonajuegos.ui.fragment

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.net.Uri
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.EditText
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.Switch
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.fragment.app.Fragment
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.example.zonajuegos.R
import com.example.zonajuegos.data.repository.AppDependencies
import com.example.zonajuegos.data.repository.BibliotecaDependencies
import com.example.zonajuegos.ui.AuthViewModel
import com.example.zonajuegos.ui.BibliotecaViewModel
import com.example.zonajuegos.util.ImageLoader
import com.example.zonajuegos.ui.LoginActivity
import com.example.zonajuegos.ui.SocialViewModel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class PerfilFragment : Fragment() {

    private lateinit var socialViewModel: SocialViewModel
    private lateinit var authViewModel: AuthViewModel
    private lateinit var bibliotecaViewModel: BibliotecaViewModel

    private lateinit var ivFotoPerfil: ImageView
    private lateinit var tvNombre: TextView
    private lateinit var tvCorreo: TextView
    private lateinit var tvDescripcion: TextView
    private lateinit var tvTotalJuegos: TextView
    private lateinit var tvCompletados: TextView

    private lateinit var switchNotificaciones: Switch
    private lateinit var switchVibracion: Switch

    private val selectorImagen =
        registerForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
            uri?.let { imagen ->
                // Vista previa inmediata de la imagen seleccionada.
                ivFotoPerfil.setImageURI(imagen)

                // Sube la imagen a Cloudinary y actualiza el perfil.
                socialViewModel.cambiarFotoPerfil(imagen)
            }
        }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        return inflater.inflate(
            R.layout.activity_perfil,
            container,
            false
        )
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        initViewModels()
        initViews(view)
        observarEstados()

        socialViewModel.cargarMiPerfil()
        cargarEstadisticas()
    }

    private fun initViewModels() {
        socialViewModel = ViewModelProvider(
            this,
            SocialViewModel.Factory(
                AppDependencies.social(
                    requireContext().applicationContext
                )
            )
        )[SocialViewModel::class.java]

        authViewModel = ViewModelProvider(
            this,
            AuthViewModel.Factory(AppDependencies.auth())
        )[AuthViewModel::class.java]

        bibliotecaViewModel = ViewModelProvider(
            this,
            BibliotecaViewModel.Factory(
                BibliotecaDependencies.repository(
                    requireContext().applicationContext
                )
            )
        )[BibliotecaViewModel::class.java]
    }

    private fun initViews(view: View) {
        view.findViewById<Button>(R.id.btnVolverPerfil)
            ?.visibility = View.GONE

        ivFotoPerfil = view.findViewById(R.id.ivFotoPerfil)
        tvNombre = view.findViewById(R.id.tvNombrePerfil)
        tvCorreo = view.findViewById(R.id.tvCorreoPerfil)
        tvDescripcion = view.findViewById(R.id.tvDescripcionPerfil)
        tvTotalJuegos = view.findViewById(R.id.tvPerfilTotalJuegos)
        tvCompletados = view.findViewById(R.id.tvPerfilCompletados)

        switchNotificaciones =
            view.findViewById(R.id.switchNotificaciones)

        switchVibracion =
            view.findViewById(R.id.switchVibracion)

        view.findViewById<Button>(R.id.btnCambiarFotoPerfil)
            .setOnClickListener {
                selectorImagen.launch("image/*")
            }

        val prefs = requireContext().getSharedPreferences(
            "ajustes_usuario",
            Context.MODE_PRIVATE
        )

        switchNotificaciones.isChecked =
            prefs.getBoolean("notificaciones", true)

        switchVibracion.isChecked =
            prefs.getBoolean("vibracion", true)

        switchNotificaciones.setOnCheckedChangeListener { _, activado ->
            prefs.edit()
                .putBoolean("notificaciones", activado)
                .apply()

            Toast.makeText(
                requireContext(),
                if (activado) "Notificaciones activadas"
                else "Notificaciones desactivadas",
                Toast.LENGTH_SHORT
            ).show()
        }

        switchVibracion.setOnCheckedChangeListener { _, activado ->
            prefs.edit()
                .putBoolean("vibracion", activado)
                .apply()

            Toast.makeText(
                requireContext(),
                if (activado) "Vibración activada"
                else "Vibración desactivada",
                Toast.LENGTH_SHORT
            ).show()
        }

        view.findViewById<Button>(R.id.btnEditarPerfil)
            .setOnClickListener {
                mostrarDialogoEditarPerfil()
            }

        view.findViewById<Button>(R.id.btnCambiarCuentaPerfil)
            .setOnClickListener {
                confirmarCambiarCuenta()
            }

        view.findViewById<Button>(R.id.btnCerrarSesionPerfil)
            .setOnClickListener {
                confirmarCierreSesion()
            }

        view.findViewById<Button>(R.id.btnBorrarCuentaPerfil)
            .setOnClickListener {
                confirmarBorrarCuenta()
            }
    }

    private fun observarEstados() {
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(
                Lifecycle.State.STARTED
            ) {
                launch {
                    socialViewModel.perfil.collect { estado ->

                        estado.perfil?.let { perfil ->
                            tvNombre.text = perfil.nombre
                            tvDescripcion.text = perfil.descripcion

                            val fotoUrl = perfil.fotoUrl

                            if (!fotoUrl.isNullOrBlank()) {
                                ImageLoader.load(ivFotoPerfil, fotoUrl)
                            } else {
                                ivFotoPerfil.setImageDrawable(null)
                            }
                        }

                        tvCorreo.text = estado.correo

                        estado.error?.let { error ->
                            Toast.makeText(
                                requireContext(),
                                error,
                                Toast.LENGTH_SHORT
                            ).show()
                        }

                        estado.mensaje?.let { mensaje ->
                            Toast.makeText(
                                requireContext(),
                                mensaje,
                                Toast.LENGTH_SHORT
                            ).show()

                            socialViewModel.limpiarMensajePerfil()
                        }
                    }
                }

                launch {
                    authViewModel.estado.collect { estado ->

                        estado.error?.let { error ->
                            Toast.makeText(
                                requireContext(),
                                error,
                                Toast.LENGTH_LONG
                            ).show()

                            authViewModel.limpiarEstado()
                        }

                        if (estado.cuentaEliminada) {
                            Toast.makeText(
                                requireContext(),
                                "Cuenta eliminada correctamente.",
                                Toast.LENGTH_LONG
                            ).show()

                            volverAlLogin()
                        }
                    }
                }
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
            maxLines = 1
        }

        val inputDescripcion = EditText(contexto).apply {
            hint = "Biografía o descripción"
            setText(tvDescripcion.text.toString())
            setTextColor(Color.WHITE)
            setHintTextColor(Color.GRAY)
            minLines = 2
            maxLines = 4
        }

        layout.addView(inputNombre)
        layout.addView(inputDescripcion)

        val dialog = AlertDialog.Builder(contexto)
            .setTitle("Editar perfil")
            .setView(layout)
            .setPositiveButton("Guardar", null)
            .setNegativeButton("Cancelar", null)
            .create()

        dialog.setOnShowListener {
            dialog.getButton(AlertDialog.BUTTON_POSITIVE)
                .setOnClickListener {

                    val nombre = inputNombre.text.toString().trim()
                    val descripcion =
                        inputDescripcion.text.toString().trim()

                    if (nombre.length !in 2..30) {
                        inputNombre.error =
                            "El nombre debe tener entre 2 y 30 caracteres."
                        return@setOnClickListener
                    }

                    if (descripcion.length > 160) {
                        inputDescripcion.error =
                            "Máximo 160 caracteres."
                        return@setOnClickListener
                    }

                    socialViewModel.guardarPerfil(
                        nombre = nombre,
                        descripcion = descripcion
                    )

                    dialog.dismiss()
                }
        }

        dialog.show()
    }

    private fun cargarEstadisticas() {
        viewLifecycleOwner.lifecycleScope.launch {
            try {
                val listaJuegos = bibliotecaViewModel.juegos.first()

                val total = listaJuegos.size
                val completados = listaJuegos.count {
                    it.estado == "Completado" ||
                            it.estado == "Todos los logros conseguidos"
                }

                tvTotalJuegos.text = total.toString()
                tvCompletados.text = completados.toString()

            } catch (_: Exception) {
                Toast.makeText(
                    requireContext(),
                    "No se pudieron cargar las estadísticas.",
                    Toast.LENGTH_SHORT
                ).show()
            }
        }
    }

    private fun confirmarCambiarCuenta() {
        AlertDialog.Builder(requireContext())
            .setTitle("Cambiar de cuenta")
            .setMessage(
                "¿Deseas cerrar la sesión actual para iniciar sesión con otra cuenta?"
            )
            .setPositiveButton("Sí, cambiar") { _, _ ->
                cerrarSesion()
            }
            .setNegativeButton("Cancelar", null)
            .show()
    }

    private fun confirmarCierreSesion() {
        AlertDialog.Builder(requireContext())
            .setTitle("Cerrar sesión")
            .setMessage(
                "¿Estás seguro de que deseas cerrar sesión de tu cuenta?"
            )
            .setPositiveButton("Sí, salir") { _, _ ->
                cerrarSesion()
            }
            .setNegativeButton("Cancelar", null)
            .show()
    }

    private fun cerrarSesion() {
        authViewModel.cerrarSesion()
        volverAlLogin()
    }

    private fun confirmarBorrarCuenta() {
        AlertDialog.Builder(requireContext())
            .setTitle("Borrar cuenta permanentemente")
            .setMessage(
                "Esta acción eliminará tu perfil y tu cuenta de usuario. ¿Estás seguro?"
            )
            .setPositiveButton("Sí, borrar cuenta") { _, _ ->
                authViewModel.borrarCuenta()
            }
            .setNegativeButton("Cancelar", null)
            .show()
    }

    private fun volverAlLogin() {
        val intent = Intent(
            requireContext(),
            LoginActivity::class.java
        ).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_CLEAR_TASK
        }

        startActivity(intent)
        activity?.finish()
    }
}
