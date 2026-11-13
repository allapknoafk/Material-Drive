package app.materialdrive.fakes

import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Request
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody

/** An OkHttpClient whose "network" is [handler]; nothing leaves the process. */
fun fakeHttp(handler: (Request) -> Response): OkHttpClient =
    OkHttpClient.Builder().addInterceptor { chain -> handler(chain.request()) }.build()

fun Request.respond(code: Int, body: String = "", contentType: String = "application/json"): Response =
    Response.Builder()
        .request(this)
        .protocol(Protocol.HTTP_1_1)
        .code(code)
        .message("fake")
        .body(body.toResponseBody(contentType.toMediaType()))
        .build()

fun readResource(name: String): String =
    object {}.javaClass.classLoader!!.getResourceAsStream(name)!!.bufferedReader().readText()
