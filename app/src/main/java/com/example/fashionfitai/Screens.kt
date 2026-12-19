
package com.example.fashionfitai

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay

private val Pink = Color(0xFFB85C78)
private val Purple = Color(0xFF382A30)

private val GradientBrush = Brush.verticalGradient(
    listOf(Pink, Pink)
)

// ---------------- SPLASH SCREEN ----------------

@Composable
fun SplashScreen(onFinished: () -> Unit) {

    LaunchedEffect(Unit) {
        delay(3000)
        onFinished()
    }

    Box(
        modifier = Modifier.fillMaxSize()
    ) {
        Image(
            painter = painterResource(
                id = R.drawable.fashion_splash
            ),
            contentDescription = "FashionFit AI Splash Screen",
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.FillBounds
        )
    }
}

// ---------------- APP LOGO ----------------

@Composable
fun AppLogo(size: androidx.compose.ui.unit.Dp) {
    Text("👗", fontSize = size.value.sp)
}

// ---------------- COMMON ----------------

@Composable
private fun AuthScaffold(
    title: String,
    subtitle: String,
    content: @Composable ColumnScope.() -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(GradientBrush)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {

            Spacer(Modifier.height(24.dp))

            AppLogo(size = 80.dp)

            Spacer(Modifier.height(16.dp))

            Text(
                title,
                color = Color.White,
                fontSize = 28.sp,
                fontWeight = FontWeight.Bold
            )

            Text(
                subtitle,
                color = Color.White.copy(alpha = 0.85f),
                fontSize = 14.sp
            )

            Spacer(Modifier.height(24.dp))

            Card(
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(
                    containerColor = Color.White
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    content = content
                )
            }

            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
private fun AppField(
    value: String,
    onChange: (String) -> Unit,
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    keyboard: KeyboardType = KeyboardType.Text,
    password: Boolean = false
) {
    var visible by remember {
        mutableStateOf(false)
    }

    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        label = { Text(label) },
        leadingIcon = {
            Icon(icon, contentDescription = null)
        },
        trailingIcon = if (password) {
            {
                IconButton(
                    onClick = { visible = !visible }
                ) {
                    Icon(
                        if (visible)
                            Icons.Filled.VisibilityOff
                        else
                            Icons.Filled.Visibility,
                        contentDescription = "Toggle password"
                    )
                }
            }
        } else null,
        visualTransformation =
            if (password && !visible)
                PasswordVisualTransformation()
            else
                VisualTransformation.None,
        keyboardOptions = KeyboardOptions(
            keyboardType =
                if (password) KeyboardType.Password
                else keyboard
        ),
        singleLine = true,
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.fillMaxWidth()
    )
}

@Composable
private fun Messages(vm: AuthViewModel) {

    vm.error?.let {
        Text(
            it,
            color = Color(0xFFD32F2F),
            fontSize = 13.sp
        )
    }

    vm.info?.let {
        Text(
            it,
            color = Color(0xFF2E7D32),
            fontSize = 13.sp
        )
    }
}

@Composable
private fun PrimaryButton(
    text: String,
    loading: Boolean,
    onClick: () -> Unit
) {
    Button(
        onClick = onClick,
        enabled = !loading,
        shape = RoundedCornerShape(14.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = Pink
        ),
        modifier = Modifier
            .fillMaxWidth()
            .height(52.dp)
    ) {
        if (loading) {
            CircularProgressIndicator(
                color = Color.White,
                strokeWidth = 2.dp,
                modifier = Modifier.size(22.dp)
            )
        } else {
            Text(
                text,
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

@Composable
private fun OrDivider() {
    Row(
        verticalAlignment = Alignment.CenterVertically
    ) {
        HorizontalDivider(
            modifier = Modifier.weight(1f)
        )

        Text(
            "  OR  ",
            color = Color.Gray,
            fontSize = 12.sp
        )

        HorizontalDivider(
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun GoogleButton(
    text: String,
    enabled: Boolean,
    onClick: () -> Unit
) {
    OutlinedButton(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, Color.LightGray),
        modifier = Modifier
            .fillMaxWidth()
            .height(52.dp)
    ) {
        Text(
            "G",
            color = Color(0xFFDB4437),
            fontWeight = FontWeight.Bold,
            fontSize = 20.sp
        )

        Spacer(Modifier.width(10.dp))

        Text(
            text,
            color = Color.DarkGray,
            fontSize = 15.sp
        )
    }
}

// ---------------- LOGIN ----------------

@Composable
fun LoginScreen(
    vm: AuthViewModel,
    onLoggedIn: () -> Unit,
    onGoSignUp: () -> Unit
) {
    val context = LocalContext.current

    var email by remember {
        mutableStateOf("")
    }

    var password by remember {
        mutableStateOf("")
    }

    AuthScaffold(
        "Welcome Back",
        "Log in to your account"
    ) {

        AppField(
            email,
            { email = it },
            "Email",
            Icons.Filled.Email,
            KeyboardType.Email
        )

        AppField(
            password,
            { password = it },
            "Password",
            Icons.Filled.Lock,
            password = true
        )

        Text(
            "Forgot password?",
            color = Pink,
            fontSize = 13.sp,
            modifier = Modifier
                .align(Alignment.End)
                .clickableNoRipple {
                    vm.resetPassword(email)
                }
        )

        Messages(vm)

        PrimaryButton("Login", vm.loading) {
            vm.login(email, password, onLoggedIn)
        }

        OrDivider()

        GoogleButton(
            "Continue with Google",
            !vm.loading
        ) {
            vm.signInWithGoogle(context, onLoggedIn)
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center
        ) {
            Text(
                "Don't have an account? ",
                color = Color.Gray,
                fontSize = 14.sp
            )

            Text(
                "Sign Up",
                color = Pink,
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp,
                modifier = Modifier.clickableNoRipple(
                    onGoSignUp
                )
            )
        }
    }
}

// ---------------- SIGN UP ----------------

@Composable
fun SignUpScreen(
    vm: AuthViewModel,
    onSignedUp: () -> Unit,
    onGoLogin: () -> Unit
) {
    val context = LocalContext.current

    var name by remember {
        mutableStateOf("")
    }

    var email by remember {
        mutableStateOf("")
    }

    var password by remember {
        mutableStateOf("")
    }

    var confirm by remember {
        mutableStateOf("")
    }

    AuthScaffold(
        "Create Account",
        "Sign up to get started"
    ) {

        AppField(
            name,
            { name = it },
            "Full name",
            Icons.Filled.Person
        )

        AppField(
            email,
            { email = it },
            "Email",
            Icons.Filled.Email,
            KeyboardType.Email
        )

        AppField(
            password,
            { password = it },
            "Password",
            Icons.Filled.Lock,
            password = true
        )

        AppField(
            confirm,
            { confirm = it },
            "Confirm password",
            Icons.Filled.Lock,
            password = true
        )

        Messages(vm)

        PrimaryButton("Sign Up", vm.loading) {
            vm.signUp(
                name,
                email,
                password,
                confirm,
                onSignedUp
            )
        }

        OrDivider()

        GoogleButton(
            "Sign up with Google",
            !vm.loading
        ) {
            vm.signInWithGoogle(context, onSignedUp)
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center
        ) {
            Text(
                "Already have an account? ",
                color = Color.Gray,
                fontSize = 14.sp
            )

            Text(
                "Login",
                color = Pink,
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp,
                modifier = Modifier.clickableNoRipple(
                    onGoLogin
                )
            )
        }
    }
}

// ---------------- HOME ----------------

@Composable
fun HomeScreen(
    vm: AuthViewModel,
    onSignOut: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(GradientBrush),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(24.dp)
        ) {

            AppLogo(size = 100.dp)

            Spacer(Modifier.height(24.dp))

            Text(
                "Welcome, ${vm.userName}!",
                color = Color.White,
                fontSize = 26.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )

            Text(
                vm.userEmail,
                color = Color.White.copy(alpha = 0.85f),
                fontSize = 14.sp
            )

            Spacer(Modifier.height(32.dp))

            Button(
                onClick = onSignOut,
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color.White,
                    contentColor = Purple
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
            ) {
                Text(
                    "Sign Out",
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

// ---------------- HELPER ----------------

private fun Modifier.clickableNoRipple(
    onClick: () -> Unit
): Modifier = this.clickable(onClick = onClick)
