package app.materialdrive

import android.os.Bundle
import android.os.SystemClock
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import app.materialdrive.core.nav.RerouteGate
import app.materialdrive.core.trip.TripTracker
import app.materialdrive.ui.drive.DriveViewModel
import app.materialdrive.ui.home.HomeViewModel

class MainActivity : ComponentActivity() {

    private val container get() = (application as MaterialDriveApp).container

    private val homeVm: HomeViewModel by viewModels {
        viewModelFactory {
            initializer {
                HomeViewModel(container.geocoder, container.location, container.tripStore, container.media, container.settings)
            }
        }
    }

    private val driveVm: DriveViewModel by viewModels {
        viewModelFactory {
            initializer {
                DriveViewModel(
                    location = container.driveLocation,
                    tracker = TripTracker(),
                    tripStore = container.tripStore,
                    routing = container.driveRouting,
                    voice = container.voice,
                    media = container.driveMedia,
                    settings = container.settings,
                    gate = RerouteGate(now = { SystemClock.elapsedRealtime() }),
                )
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent { AppRoot(container, homeVm, driveVm) }
    }

    // Music sessions are only watched while the app is visible; resuming also picks up a freshly granted access.
    override fun onResume() {
        super.onResume()
        container.media.start()
    }

    override fun onPause() {
        container.media.stop()
        super.onPause()
    }
}
