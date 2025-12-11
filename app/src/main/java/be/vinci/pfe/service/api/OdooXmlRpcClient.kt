package be.vinci.pfe.service.api

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.apache.xmlrpc.client.XmlRpcClient
import org.apache.xmlrpc.client.XmlRpcClientConfigImpl
import java.net.URL

class OdooXmlRpcClient {

    // ---------- COMMON (auth) ----------

    private val commonConfig = XmlRpcClientConfigImpl().apply {
        serverURL = URL("${OdooConfig.BASE_URL}/xmlrpc/2/common")
    }

    // ---------- OBJECT (models) ----------

    private val objectConfig = XmlRpcClientConfigImpl().apply {
        serverURL = URL("${OdooConfig.BASE_URL}/xmlrpc/2/object")
    }

    /**
     * Appelle Odoo /xmlrpc/2/common authenticate
     * @return uid si succès, null si login/mdp incorrects
     */
    suspend fun authenticate(login: String, password: String): Int? =
        withContext(Dispatchers.IO) {
            val client = XmlRpcClient().apply { setConfig(commonConfig) }

            return@withContext try {
                val result = client.execute(
                    "authenticate",
                    arrayOf(
                        OdooConfig.DB,
                        login,
                        password,
                        mapOf<String, Any>()
                    )
                )

                when (result) {
                    is Int -> if (result > 0) result else null
                    else -> null
                }
            } catch (e: Exception) {
                android.util.Log.e("OdooAuth", "Exception in authenticate: ${e.message}", e)
                null
            }
        }


    // ---------- HELPERS POUR OBJECTS ----------

    @Suppress("UNCHECKED_CAST")
    private fun buildDomain(domain: List<List<Any>>): Array<Any> =
        domain.map { it.toTypedArray() as Any }.toTypedArray()

    /**
     * Appel générique à search_read sur un modèle Odoo.
     *
     * @param uid uid Odoo obtenu après authenticate
     * @param password le même mdp que celui passé à authenticate
     */
    @Suppress("UNCHECKED_CAST")
    suspend fun searchRead(
        uid: Int,
        password: String,
        model: String,
        domain: List<List<Any>>,
        fields: List<String>
    ): List<Map<String, Any?>> = withContext(Dispatchers.IO) {
        val client = XmlRpcClient().apply { setConfig(objectConfig) }

        val result = client.execute(
            "execute_kw",
            arrayOf(
                OdooConfig.DB,
                uid,
                password,
                model,
                "search_read",
                arrayOf(buildDomain(domain)),
                mapOf("fields" to fields.toTypedArray())
            )
        ) as Array<*>

        result.map { it as Map<String, Any?> }
    }
    suspend fun callMethod(
        uid: Int,
        password: String,
        model: String,
        method: String,
        args: List<Any?> = emptyList(),
        kwargs: Map<String, Any?> = emptyMap()
    ): Any? = withContext(Dispatchers.IO) {
        // même pattern que searchRead : client local configuré avec objectConfig
        val client = XmlRpcClient().apply { setConfig(objectConfig) }

        client.execute(
            "execute_kw",
            arrayOf(
                OdooConfig.DB,
                uid,
                password,
                model,
                method,
                args.toTypedArray(), // liste des args positionnels
                kwargs               // args nommés (souvent vide)
            )
        )
    }

}