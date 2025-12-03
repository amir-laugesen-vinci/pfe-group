package be.vinci.pfe.ui.screens

import android.view.ViewDebug
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import java.lang.String

@Composable
fun HomeScreen(paddingValues: PaddingValues){
    Text(
        text = "Hello World",
        modifier = Modifier.padding(paddingValues)
    )
}