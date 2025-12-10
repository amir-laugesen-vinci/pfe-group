package be.vinci.pfe.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import be.vinci.pfe.model.dto.EmployeeDto

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EmployeeSelector(
    teamMembers: List<EmployeeDto>,
    currentSelection: EmployeeDto?, // null = "Me"
    onEmployeeSelected: (EmployeeDto?) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }

    // Text to display: either the selected employee's name or "My Calendar (Me)"
    val displayText = currentSelection?.name ?: "My Calendar (Me)"

    // Your app's primary red color
    val primaryColor = Color(0xFFC9372E)

    ExposedDropdownMenuBox(
        expanded = expanded,
        onExpandedChange = { expanded = it },
        modifier = Modifier.fillMaxWidth()
    ) {
        OutlinedTextField(
            value = displayText,
            onValueChange = {},
            readOnly = true,
            label = { Text("View schedule of") }, // Translated to English
            leadingIcon = {
                Icon(
                    imageVector = Icons.Default.Person,
                    contentDescription = null,
                    tint = primaryColor
                )
            },
            trailingIcon = {
                ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded)
            },
            colors = ExposedDropdownMenuDefaults.outlinedTextFieldColors(
                focusedBorderColor = primaryColor,
                unfocusedBorderColor = Color.Gray,
                focusedLabelColor = primaryColor,
                focusedContainerColor = Color.White,
                unfocusedContainerColor = Color.White
            ),
            modifier = Modifier
                .menuAnchor()
                .fillMaxWidth(),
            shape = RoundedCornerShape(12.dp)
        )

        ExposedDropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            modifier = Modifier.background(Color.White)
        ) {
            // Option 1: Back to "Me"
            DropdownMenuItem(
                text = {
                    Text(
                        text = "My Calendar (Me)", // Translated
                        fontWeight = FontWeight.Bold
                    )
                },
                onClick = {
                    onEmployeeSelected(null) // null = Me
                    expanded = false
                },
                leadingIcon = {
                    Icon(Icons.Default.Person, contentDescription = null, tint = primaryColor)
                }
            )

            HorizontalDivider()

            // Option 2: Team members list
            teamMembers.forEach { employee ->
                DropdownMenuItem(
                    text = { Text(employee.name) },
                    onClick = {
                        onEmployeeSelected(employee)
                        expanded = false
                    },
                    contentPadding = PaddingValues(horizontal = 16.dp)
                )
            }
        }
    }
}