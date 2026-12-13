package com.hilal.fochat

import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview

@Preview(name = "sign-in", widthDp = 360, heightDp = 780, showBackground = true)
@Composable
fun SignInPreview() {
    SignInScreen(
        busy = false,
        error = null,
        onCreateProfile = {},
        onForgetPassword = {},
        onSubmit = { _, _, _ -> },
        onGitHub = {},
        onGoogle = {},
    )
}

@Preview(name = "create-profile", widthDp = 360, heightDp = 780, showBackground = true)
@Composable
fun CreateProfilePreview() {
    CreateProfileScreen(busy = false, error = null, onBack = {}, onSubmit = { _, _ -> })
}
