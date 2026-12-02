package app.materialdrive

import android.app.Application
import android.content.Context
import androidx.datastore.preferences.preferencesDataStore
import app.materialdrive.core.demo.DemoLocationSource
import app.materialdrive.core.demo.DemoMedia
import app.materialdrive.core.demo.DemoRoutingClient
import app.materialdrive.core.location.LocationSource
import app.materialdrive.core.location.PlatformLocationSource
import app.materialdrive.core.location.SharedLocationSource
import app.materialdrive.core.location.SwitchingLocationSource
import app.materialdrive.core.media.MediaController
import app.materialdrive.core.media.SessionMediaController
import app.materialdrive.core.media.SwitchingMediaController
import app.materialdrive.core.nav.Geocoder
import app.materialdrive.core.nav.NominatimGeocoder
import app.materialdrive.core.nav.OrsRoutingClient
import app.materialdrive.core.nav.RoutingClient
import app.materialdrive.core.nav.SwitchingRoutingClient
import app.materialdrive.core.nav.TtsVoice
import app.materialdrive.core.nav.Voice
import app.materialdrive.core.places.MangroveReviewsClient
import app.materialdrive.core.places.OverpassPlacesClient
import app.materialdrive.core.places.PlacesClient
import app.materialdrive.core.places.ReviewsClient
import app.materialdrive.core.settings.DataStoreSettingsStore
import app.materialdrive.core.settings.Servers
import app.materialdrive.core.settings.SettingsStore
import app.materialdrive.core.trip.DataStoreTripStore
import app.materialdrive.core.trip.TripStore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import okhttp3.OkHttpClient

private val Context.driveDataStore by preferencesDataStore(name = "material_drive")

class AppContainer(context: Context) {
    private val app = context.applicationContext
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val http = OkHttpClient()

    @Volatile private var orsKey = ""
    @Volatile private var routingServer = Servers.ROUTING
    @Volatile private var searchServer = Servers.SEARCH
    @Volatile private var placesServer = Servers.PLACES
    @Volatile private var reviewsServer = Servers.REVIEWS
    @Volatile private var demo = false
    private val demoOn = MutableStateFlow(false)

    val settings: SettingsStore = DataStoreSettingsStore(app.driveDataStore)
    val tripStore: TripStore = DataStoreTripStore(app.driveDataStore)
    val geocoder: Geocoder = NominatimGeocoder(
        http,
        userAgent = "MaterialDrive/${versionName()}",
        baseUrl = { searchServer },
    )
    val places: PlacesClient = OverpassPlacesClient(
        http,
        userAgent = "MaterialDrive/${versionName()}",
        baseUrl = { placesServer },
    )
    val reviews: ReviewsClient = MangroveReviewsClient(
        http,
        userAgent = "MaterialDrive/${versionName()}",
        baseUrl = { reviewsServer },
    )
    val routing: RoutingClient = OrsRoutingClient(http, keyProvider = { orsKey }, baseUrl = { routingServer })
    val location: LocationSource = SharedLocationSource(PlatformLocationSource(app), scope)
    val driveLocation: LocationSource = SwitchingLocationSource(location, DemoLocationSource(), isDemo = { demo })
    val driveRouting: RoutingClient = SwitchingRoutingClient(routing, DemoRoutingClient(), isDemo = { demo })
    val media = SessionMediaController(app)
    val driveMedia: MediaController = SwitchingMediaController(media, DemoMedia(scope), demoOn, scope)
    val voice: Voice = TtsVoice(app)

    init {
        scope.launch {
            settings.settings.collect {
                orsKey = it.orsKey
                routingServer = Servers.routing(it)
                searchServer = Servers.search(it)
                placesServer = Servers.places(it)
                reviewsServer = Servers.reviews(it)
                demo = it.demo
                demoOn.value = it.demo
            }
        }
    }

    private fun versionName(): String =
        app.packageManager.getPackageInfo(app.packageName, 0).versionName ?: "0"
}

class MaterialDriveApp : Application() {
    val container by lazy { AppContainer(this) }
}
