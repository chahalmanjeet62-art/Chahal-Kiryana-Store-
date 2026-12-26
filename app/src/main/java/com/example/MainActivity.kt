package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.AppDatabase
import com.example.data.StorePreferences
import com.example.data.StoreRepository
import com.example.ui.ChahalKiryanaApp
import com.example.ui.theme.ChahalKiryanaTheme
import com.example.ui.viewmodel.StoreViewModel
import com.example.util.ProductImageStorage

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val appCtx = applicationContext
        val database = AppDatabase.getInstance(appCtx)
        val repository = StoreRepository(database.storeDao())
        val preferences = StorePreferences(appCtx)

        setContent {
            ChahalKiryanaTheme(darkTheme = false) {
                val storeViewModel: StoreViewModel = viewModel(
                    factory = StoreViewModel.Factory(
                        repository = repository,
                        preferences = preferences,
                        onDeleteManagedImage = { path ->
                            ProductImageStorage.deleteImageFileIfManaged(appCtx, path)
                        },
                    ),
                )
                ChahalKiryanaApp(viewModel = storeViewModel)
            }
        }
    }
}
