package com.example.usercredentials

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.usercredentials.session.SessionLabSection

@Composable
fun UserCredentialsScreen(
    modifier: Modifier = Modifier,
    viewModel: UserCredentialsViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    Column(modifier = modifier.verticalScroll(rememberScrollState())) {
        RegisterScreen(
            state = state,
            onRegisterUser = viewModel::onRegisterUser,
            onEvent = viewModel::onEvent
        )
        SessionLabSection(modifier = Modifier.padding(16.dp))
    }
}

@Composable
fun RegisterScreen(
    state: RegisterUiModel,
    onRegisterUser: (RegisterUiModel.() -> RegisterUiModel) -> Unit,
    onEvent: (RegisterStateEvents) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.padding(16.dp)) {
        CustomTextFields(label = "Full Name", value = state.name) { v ->
            onRegisterUser { copy(name = v) }
        }

        CustomTextFields(
            label = "Age",
            value = if (state.age == 0) "" else state.age.toString(),
            keyboardType = KeyboardType.Number,
        ) { v -> onRegisterUser { copy(age = v.toIntOrNull() ?: 0) } }

        CustomTextFields(label = "Gender", value = state.gender) { v ->
            onRegisterUser { copy(gender = v) }
        }

        CustomTextFields(label = "Career", value = state.career) { v ->
            onRegisterUser { copy(career = v) }
        }

        CustomTextFields(
            label = "Salary",
            value = if (state.salary == 0) "" else state.salary.toString(),
            prefix = "$",
            keyboardType = KeyboardType.Number,
            imeAction = ImeAction.Done,
        ) { v -> onRegisterUser { copy(salary = v.toIntOrNull() ?: 0) } }


        Button(
            onClick = { onEvent(RegisterStateEvents.OnTapOFSubmit) },
            enabled = state.submitStatus != SubmitStatus.Loading
        ) {
            Text("Submit Details")
        }

        when (state.submitStatus) {
            SubmitStatus.Idle -> Unit
            SubmitStatus.Loading -> CircularProgressIndicator()
            SubmitStatus.Success -> Text("Details submitted")
            SubmitStatus.Error -> Text("Couldn't submit, try again", color = MaterialTheme.colorScheme.error)
        }
    }
}

@Composable
fun CustomTextFields(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    prefix: String? = null,
    keyboardType: KeyboardType = KeyboardType.Text,
    imeAction: ImeAction = ImeAction.Next,
    onValueChange: (String) -> Unit,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier,
        label = { Text(label) },
        prefix = prefix?.let { { Text(it) } },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType, imeAction = imeAction)
    )
}
