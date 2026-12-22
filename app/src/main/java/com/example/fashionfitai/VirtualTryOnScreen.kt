
package com.example.fashionfitai

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import java.io.File

private val TryOnPink = Color(0xFFB85C78)
private val TryOnCream = Color(0xFFFFFAF7)

@Composable
fun VirtualTryOnScreen(
    personPhotoPath: String?,
    clothes: List<String>,
    categories: Map<String, String>,
    photoPaths: Map<String, String>,
    onPickPersonPhoto: () -> Unit,
    onTakePersonPhoto: () -> Unit
) {
    val selectedGarment = rememberSaveable {
        mutableStateOf<String?>(null)
    }

    val supportedCategories = setOf(
        "Shirt",
        "T-Shirt",
        "Jeans",
        "Trousers",
        "Dress",
        "Traditional Dress"
    )

    val garments = clothes.filter {
        categories[it] in supportedCategories &&
                photoPaths[it] != null
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(TryOnCream)
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text(
            "Virtual Outfit Try-On",
            fontSize = 24.sp,
            fontWeight = FontWeight.Bold,
            color = TryOnPink
        )

        Text(
            "Preview your wardrobe clothes on your own photo.",
            color = Color.Gray
        )

        Text(
            "1. Select Your Photo",
            fontWeight = FontWeight.Bold,
            fontSize = 18.sp
        )

        if (personPhotoPath != null &&
            File(personPhotoPath).exists()
        ) {
            AsyncImage(
                model = File(personPhotoPath),
                contentDescription = "Your full body photo",
                modifier = Modifier
                    .fillMaxWidth()
                    .height(300.dp),
                contentScale = androidx.compose.ui.layout.ContentScale.Fit
            )
        } else {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(180.dp)
                    .background(
                        Color(0xFFFCEEF2),
                        RoundedCornerShape(16.dp)
                    )
            ) {
                Text(
                    "Your photo will appear here",
                    modifier = Modifier.padding(20.dp),
                    color = Color.Gray
                )
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedButton(
                onClick = onTakePersonPhoto,
                modifier = Modifier.weight(1f)
            ) {
                Text("Camera")
            }

            OutlinedButton(
                onClick = onPickPersonPhoto,
                modifier = Modifier.weight(1f)
            ) {
                Text("Gallery")
            }
        }

        HorizontalDivider()

        Text(
            "2. Select Clothing",
            fontWeight = FontWeight.Bold,
            fontSize = 18.sp
        )

        if (garments.isEmpty()) {
            Text(
                "No supported clothing photos found. " +
                        "Add a shirt, trousers, jeans or dress to your wardrobe.",
                color = Color.Gray
            )
        }

        garments.forEach { item ->
            val path = photoPaths[item] ?: return@forEach
            val selected = selectedGarment.value == item

            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable {
                        selectedGarment.value = item
                    },
                colors = CardDefaults.cardColors(
                    containerColor = if (selected)
                        Color(0xFFFCE0E9)
                    else
                        Color.White
                ),
                shape = RoundedCornerShape(14.dp),
                border = if (selected)
                    androidx.compose.foundation.BorderStroke(
                        2.dp, TryOnPink
                    )
                else null
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    AsyncImage(
                        model = File(path),
                        contentDescription = item,
                        modifier = Modifier.size(90.dp),
                        contentScale =
                            androidx.compose.ui.layout.ContentScale.Crop
                    )

                    Column(
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(
                            item,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            categories[item] ?: "Clothing",
                            color = Color.Gray,
                            fontSize = 12.sp
                        )
                        if (selected) {
                            Text(
                                "Selected",
                                color = TryOnPink,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }

        HorizontalDivider()

        Text(
            "3. Offline AI Engine",
            fontWeight = FontWeight.Bold,
            fontSize = 18.sp
        )

        Text(
            "Mobile-VTON model integration is the next stage. " +
                    "Your photos remain on this device in the offline workflow."
        )

        Button(
            onClick = {},
            enabled = false,
            modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.buttonColors(
                disabledContainerColor = Color.LightGray
            )
        ) {
            Text("Offline AI Model – Integration Pending")
        }

        Text(
            "The AI model must be installed and validated before " +
                    "generating realistic try-on results.",
            fontSize = 12.sp,
            color = Color.Gray
        )
    }
}
