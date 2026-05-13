package com.github.giacomeglio.applogcallback

import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.annotation.RequiresApi
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.InputChip
import androidx.compose.material3.InputChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import androidx.compose.ui.unit.dp
import com.github.giacomeglio.applogcallback.ui.theme.MyApplicationTheme
import com.github.giacomeglio.liblogcallback.LogActivity
import com.github.giacomeglio.liblogcallback.LogSingleton

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                MyApplicationPreview(LogSingleton.getInstance().getMinimumPriority())
            }
        }
    }
}

@Composable
fun EditableChip(text: String, onLog: (String) -> Unit) {
    var enabled by remember { mutableStateOf(true) }
    var value by rememberSaveable(stateSaver = TextFieldValue.Saver) {
        mutableStateOf(
            TextFieldValue()
        )
    }
    InputChip(
        onClick = {
            enabled = !enabled
        },
        label = {
            Column(
                verticalArrangement = Arrangement.SpaceBetween,
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    modifier = Modifier
                        .height(20.dp),
                    text = text
                )
                BasicTextField(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(bottom = 20.dp)
                        .background(Color.LightGray, RoundedCornerShape(4.dp))
                        .padding(all = 8.dp),
                    minLines = 3,
                    textStyle = MaterialTheme.typography.bodyMedium,
                    value = value,
                    onValueChange = {
                        value = it
                    }
                )
            }
        },
        selected = enabled,
        trailingIcon = {
            IconButton(
                modifier = Modifier
                    .size(InputChipDefaults.IconSize),
                onClick = {
                    val text = value.text
                    if (text.isNotEmpty()) {
                        onLog(text)
                        value = TextFieldValue()
                    }
                }
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.Send,
                    contentDescription = "Send"
                )
            }
        },
    )
}

@Composable
fun ChipGroup(modifier: Modifier = Modifier, priority: Int) {
    LazyColumn(
        modifier = modifier
            .fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(1.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        itemsIndexed(((if (priority == 1) 2 else priority)..7).toList()) { _, i ->
            val text = when (i) {
                2 -> "VERBOSE"
                3 -> "DEBUG"
                4 -> "INFO"
                5 -> "WARN"
                6 -> "ERROR"
                else -> "ASSERT"
            }
            val tag = "My log tag"
            EditableChip(
                text = text,
            ) { string ->
                Log.println(i, tag, string)
            }
        }
    }
}

@Composable
fun MinimalDropdownMenu() {
    val context = LocalContext.current
    var expanded by remember { mutableStateOf(false) }
    IconButton(
        onClick = {
            throw RuntimeException() // Crash Application - display uncaught exception stack trace on screen (works in the release build)
        }
    ) {
        Icon(
            imageVector = ImageVector.vectorResource(id = R.drawable.electric_bolt_24px),
            contentDescription = "Crash"
        )
    }
    Box(
        modifier = Modifier
            .padding(
                start = 0.dp,
                top = 16.dp,
                end = 16.dp,
                bottom = 16.dp
            )
    ) {
        IconButton(
            onClick = {
                expanded = !expanded
            }
        ) {
            Icon(
                imageVector = Icons.Default.MoreVert,
                contentDescription = "More options"
            )
        }
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false }
        ) {
            DropdownMenuItem(
                text = {
                    Text(
                        text = stringResource(com.github.giacomeglio.liblogcallback.R.string.lib_name)
                    )
                },
                onClick = {
                    val intent = Intent(context, LogActivity::class.java)
                    intent.flags = Intent.FLAG_ACTIVITY_NEW_DOCUMENT
                    context.startActivity(intent)
                    expanded = false
                }
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TopBarNavigation(priority: Int) {
    Scaffold(
        modifier = Modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = stringResource(R.string.app_name),
                    )
                },
                actions = {
                    MinimalDropdownMenu()
                },
            )
        },
    ) { innerPadding ->
        ChipGroup(
            modifier = Modifier.padding(innerPadding),
            priority = priority
        )
    }
}

@RequiresApi(Build.VERSION_CODES.R)
@Preview(showBackground = true)
@Composable
fun MyApplicationPreview(@PreviewParameter(PriorityPreviewProvider::class) priority: Int) {
    MyApplicationTheme {
        TopBarNavigation(priority = priority)
    }
}

class PriorityPreviewProvider : PreviewParameterProvider<Int> {
    override val values: Sequence<Int> = sequenceOf(4)
}