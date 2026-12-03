package pe.apio.mobile.datos

import android.app.Activity
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import androidx.credentials.exceptions.NoCredentialException
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenParsingException

/**
 * Abre la hoja de cuentas de Google del telefono con Credential Manager y
 * devuelve el ID token de la cuenta elegida. [clienteWeb] es el OAuth client
 * de tipo "Web" (el mismo GOOGLE_CLIENT_ID del auth-service): Google emite el
 * token para ese cliente y el backend lo verifica con el mismo valor.
 * Ningun fallo sale como excepcion: todo termina en un [ResultadoCuentaGoogle].
 */
class SelectorCuentaGoogleAndroid(
    private val activity: Activity,
    private val clienteWeb: String,
) : SelectorCuentaGoogle {

    override suspend fun elegir(): ResultadoCuentaGoogle {
        val opcion = GetGoogleIdOption.Builder()
            // false: muestra todas las cuentas del telefono, no solo las que
            // ya usaron APIO antes.
            .setFilterByAuthorizedAccounts(false)
            .setServerClientId(clienteWeb)
            .setAutoSelectEnabled(false)
            .build()
        val pedido = GetCredentialRequest.Builder().addCredentialOption(opcion).build()

        return try {
            val credencial = CredentialManager.create(activity).getCredential(activity, pedido).credential
            if (credencial is CustomCredential &&
                credencial.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
            ) {
                ResultadoCuentaGoogle.Elegida(GoogleIdTokenCredential.createFrom(credencial.data).idToken)
            } else {
                ResultadoCuentaGoogle.Fallo("Google no devolvio una cuenta valida")
            }
        } catch (_: GetCredentialCancellationException) {
            ResultadoCuentaGoogle.Cancelado
        } catch (_: NoCredentialException) {
            ResultadoCuentaGoogle.Fallo(
                "No hay cuentas de Google en este telefono. Agrega una en Ajustes > Cuentas.",
            )
        } catch (_: GoogleIdTokenParsingException) {
            ResultadoCuentaGoogle.Fallo("Google no devolvio una cuenta valida")
        } catch (_: GetCredentialException) {
            ResultadoCuentaGoogle.Fallo("No se pudo abrir el selector de cuentas de Google")
        }
    }
}
