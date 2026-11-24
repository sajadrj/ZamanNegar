package ir.sajadrj.ZamanNegar

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.MilitaryTech
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.hilt.navigation.compose.hiltViewModel
import dagger.hilt.android.AndroidEntryPoint
import ir.sajadrj.ZamanNegar.ui.auth.AuthScreen
import ir.sajadrj.ZamanNegar.ui.map.MapScreen
import ir.sajadrj.ZamanNegar.ui.map.MapViewModel
import ir.sajadrj.ZamanNegar.ui.passport.PassportScreen
import ir.sajadrj.ZamanNegar.ui.theme.ZamanNegarTheme

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            ZamanNegarTheme {
                val viewModel: MapViewModel = hiltViewModel()
                var selectedTab by remember { mutableIntStateOf(0) }

                Scaffold(
                    bottomBar = {
                        NavigationBar {
                            NavigationBarItem(
                                selected = selectedTab == 0,
                                onClick = { selectedTab = 0 },
                                icon = { Icon(Icons.Default.Explore, contentDescription = null) },
                                label = { Text("نقشه تاریخ") }
                            )
                            NavigationBarItem(
                                selected = selectedTab == 1,
                                onClick = { selectedTab = 1 },
                                icon = { Icon(Icons.Default.MilitaryTech, contentDescription = null) },
                                label = { Text("پاسپورت من") }
                            )
                            NavigationBarItem(
                                selected = selectedTab == 2,
                                onClick = { selectedTab = 2 },
                                icon = { Icon(Icons.Default.AccountCircle, contentDescription = null) },
                                label = { Text("حساب من") }
                            )
                        }
                    }
                ) { innerPadding ->
                    Surface(modifier = Modifier.padding(innerPadding)) {
                        when (selectedTab) {
                            0 -> MapScreen(viewModel = viewModel)
                            1 -> PassportScreen(
                                viewModel = viewModel,
                                onNavigateToLandmark = { landmark ->
                                    viewModel.exploreCoordinates(landmark.lat, landmark.lng)
                                    viewModel.selectLandmark(landmark)
                                    selectedTab = 0
                                }
                            )
                            2 -> AuthScreen()
                        }
                    }
                }
            }
        }
    }
}
