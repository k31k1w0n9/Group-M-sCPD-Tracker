package com.example.scpd_tracker.ui.auth

import com.example.scpd_tracker.R
import com.example.scpd_tracker.model.AccountRole
import com.example.scpd_tracker.model.SignInResult
import com.example.scpd_tracker.ui.components.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.autofill.ContentType
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.input.*
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.zIndex
import com.example.scpd_tracker.ui.theme.ScpdTheme

@Composable
internal fun RolePicker(selected: AccountRole, onSelect: (AccountRole) -> Unit, onContinue: () -> Unit) {
    val spacing = ScpdTheme.spacing
    val type = MaterialTheme.typography
    EntryCanvas(expanded = true) {
        Text("Welcome to s-CPD", Modifier.semantics { heading() }, style = type.headlineSmall)
        Text("Choose your role before you sign in.", style = type.titleSmall)
        Column(
            Modifier.fillMaxWidth().selectableGroup(),
            verticalArrangement = Arrangement.spacedBy(spacing.space3),
        ) {
            RoleOption(AccountRole.Committee, "Organise club events and manage attendance.", Icons.Rounded.Groups, selected, onSelect)
            RoleOption(AccountRole.Student, "Discover events and track your development.", Icons.Rounded.School, selected, onSelect)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(spacing.space2), verticalAlignment = Alignment.Top) {
            Icon(Icons.Rounded.Info, contentDescription = null, Modifier.size(18.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
            Text("Your university sign-in confirms which role you can use.", style = type.bodySmall)
        }
        // Form actions close the form, so the primary action is always the last item.
        PrimaryAction("Continue", teal = true, onClick = onContinue)
    }
}

@Composable
private fun RoleOption(
    role: AccountRole, description: String, icon: ImageVector, selectedRole: AccountRole, onSelect: (AccountRole) -> Unit,
) {
    val selected = role == selectedRole
    val spacing = ScpdTheme.spacing
    val colors = MaterialTheme.colorScheme
    Surface(
        shape = MaterialTheme.shapes.large,
        color = if (selected) colors.secondaryContainer else colors.surfaceContainerLowest,
        contentColor = colors.onSurface,
        border = BorderStroke(if (selected) 2.dp else 1.dp, if (selected) colors.secondary else colors.outlineVariant),
    ) {
        Row(
            Modifier.fillMaxWidth().heightIn(min = 100.dp)
                .selectable(selected, role = Role.RadioButton, onClick = { onSelect(role) }).padding(spacing.space4),
            horizontalArrangement = Arrangement.spacedBy(spacing.space3), verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                Modifier.size(44.dp).background(
                    if (selected) colors.surfaceContainerLowest else colors.background, MaterialTheme.shapes.small,
                ),
                contentAlignment = Alignment.Center,
            ) {
                Icon(icon, contentDescription = null, Modifier.size(24.dp), tint = colors.onSurface)
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(spacing.space1)) {
                Text(role.label, style = MaterialTheme.typography.titleMedium)
                Text(description, style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant)
            }
            // Radio indicator: unselected ring uses the 3:1 outline token, not #CFD4D8 (audit 3.6).
            Box(
                Modifier.size(24.dp).background(if (selected) colors.secondary else colors.surfaceContainerLowest, CircleShape)
                    .border(1.5.dp, if (selected) colors.secondary else colors.outline, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                if (selected) Icon(Icons.Rounded.Check, contentDescription = null, Modifier.size(16.dp), tint = colors.onSecondary)
            }
        }
    }
}

@Composable
internal fun SignIn(
    role: AccountRole,
    email: String,
    password: String,
    error: SignInResult?,
    isSubmitting: Boolean,
    onEmail: (String) -> Unit,
    onPassword: (String) -> Unit,
    onSignIn: () -> Unit,
    onChangeRole: () -> Unit,
    onPasswordHelp: () -> Unit,
    onContinueAsStudent: () -> Unit,
    onReturnToSignIn: () -> Unit,
) {
    val student = role == AccountRole.Student
    val passwordFocus = remember { FocusRequester() }
    val focus = LocalFocusManager.current
    val keyboard = LocalSoftwareKeyboardController.current
    val submit = {
        keyboard?.hide()
        focus.clearFocus(force = true)
        onSignIn()
    }
    val colors = MaterialTheme.colorScheme
    val type = MaterialTheme.typography
    EntryCanvas(expanded = true, committee = !student) {
        // 48dp text button with a real icon, replacing the 17px "‹ Change role" text (audit 2.7, 3.10).
        TextButton(onClick = onChangeRole, contentPadding = PaddingValues(horizontal = ScpdTheme.spacing.space2)) {
            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = null, Modifier.size(18.dp))
            Spacer(Modifier.width(ScpdTheme.spacing.space1))
            Text("Change role", style = type.labelMedium)
        }
        Text("Sign in to s-CPD", Modifier.semantics { heading() }, style = type.headlineSmall)
        // Role badge as a solid-container chip. Teal or gold text on white was 2.52:1 / 1.97:1 (audit 3.3, 3.4).
        if (student) {
            TagChip("Student account", colors.secondaryContainer, colors.onSecondaryContainer, Icons.Rounded.School)
        } else {
            TagChip("Committee account", colors.tertiaryContainer, colors.onTertiaryContainer, Icons.Rounded.Groups)
        }
        Text("Use your university email and password.", style = type.bodySmall)
        AuthField(
            label = "University email", value = email, placeholder = "name@nottingham.edu.my",
            onValueChange = onEmail, keyboardType = KeyboardType.Email, imeAction = ImeAction.Next,
            onIme = { passwordFocus.requestFocus() },
        )
        AuthField(
            label = "Password", value = password, placeholder = "Enter your password",
            onValueChange = onPassword, keyboardType = KeyboardType.Password, imeAction = ImeAction.Done,
            onIme = submit,
            focusRequester = passwordFocus, secret = true,
        )
        TextButton(onClick = onPasswordHelp, contentPadding = PaddingValues(horizontal = ScpdTheme.spacing.space2)) {
            Text("Forgot password?", style = type.titleSmall)
        }
        if (error != null && error !is SignInResult.Success) {
            SignInNotice(student = student, error = error)
        }
        if (error == SignInResult.RoleNotAllowed && !student) {
            PrimaryAction("Use Student", onClick = onContinueAsStudent)
            SecondaryAction("Back", onClick = onReturnToSignIn)
        } else {
            // Disabled while the request is in flight, so a double tap can't send two sign-ins.
            PrimaryAction(if (isSubmitting) "Signing in…" else "Sign in", enabled = !isSubmitting, onClick = submit)
        }
    }
}

/** Sign-in problems are an inline banner above the form actions, never a dialog. One title, one short line. */
@Composable
private fun SignInNotice(student: Boolean, error: SignInResult) {
    val roleNotAllowed = error == SignInResult.RoleNotAllowed
    when {
        error == SignInResult.Offline -> StatusBanner(
            "No connection", body = "Signing in needs internet. Reconnect and try again.", tone = BannerTone.Warning,
        )
        roleNotAllowed && student -> StatusBanner(
            "This is a committee account", body = "Change your role to continue.", tone = BannerTone.Warning,
        )
        roleNotAllowed -> StatusBanner(
            "No committee access", body = "This account can only sign in as a student. Use Student to continue.", tone = BannerTone.Warning,
        )
        else -> StatusBanner(
            "Email or password not recognised", body = "Check your details and try again.", tone = BannerTone.Warning,
        )
    }
}

@Composable
private fun AuthField(
    label: String, value: String, placeholder: String, onValueChange: (String) -> Unit,
    keyboardType: KeyboardType, imeAction: ImeAction, onIme: () -> Unit,
    focusRequester: FocusRequester = remember { FocusRequester() }, secret: Boolean = false,
) {
    var focused by remember { mutableStateOf(false) }
    // Every secret field starts masked; the eye reveals it until tapped again.
    var revealed by rememberSaveable { mutableStateOf(false) }
    val spacing = ScpdTheme.spacing
    val colors = MaterialTheme.colorScheme
    val type = MaterialTheme.typography
    val shape = MaterialTheme.shapes.medium
    BasicTextField(
        value = value, onValueChange = onValueChange,
        modifier = Modifier.fillMaxWidth().focusRequester(focusRequester)
            .onFocusChanged { focused = it.isFocused }.semantics {
                contentDescription = label
                // Tells autofill and password managers what the field holds (WCAG 1.3.5).
                contentType = if (secret) ContentType.Password else ContentType.EmailAddress + ContentType.Username
            },
        singleLine = true,
        textStyle = type.bodyLarge.copy(color = colors.onSurface),
        cursorBrush = SolidColor(colors.primary),
        visualTransformation = if (secret && !revealed) PasswordVisualTransformation() else VisualTransformation.None,
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType, imeAction = imeAction, autoCorrectEnabled = false),
        keyboardActions = KeyboardActions(onNext = { onIme() }, onDone = { onIme() }),
        decorationBox = { inner ->
            Column(
                Modifier.fillMaxWidth().heightIn(min = 76.dp)
                    .background(colors.surfaceContainerLowest, shape)
                    // Unfocused border uses the 4.21:1 outline token; #CFD4D8 was 1.49:1 (audit 3.6).
                    .border(if (focused) 2.dp else 1.dp, if (focused) colors.primary else colors.outline, shape)
                    .padding(horizontal = spacing.space4, vertical = spacing.space3),
                verticalArrangement = Arrangement.spacedBy(spacing.space1),
            ) {
                Text(label, style = type.labelSmall, color = colors.onSurfaceVariant)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.weight(1f)) {
                        if (value.isEmpty()) Text(placeholder, style = type.bodyLarge, color = ScpdTheme.colors.textTertiary)
                        inner()
                    }
                    if (secret) {
                        // 48dp target; the label says what a tap will do, and the state is announced.
                        IconButton(
                            onClick = { revealed = !revealed },
                            modifier = Modifier.size(48.dp).semantics { stateDescription = if (revealed) "Password shown" else "Password hidden" },
                        ) {
                            Icon(
                                // The icon shows the current state: crossed eye while the password is hidden.
                                if (revealed) Icons.Rounded.Visibility else Icons.Rounded.VisibilityOff,
                                contentDescription = if (revealed) "Hide password" else "Show password",
                                tint = colors.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        },
    )
}

/** Figma v3 entry hero: "Your campus." and "Your community." on one line each, the line under it beside Gilbert. */
@Composable
private fun HeroCopy(modifier: Modifier = Modifier, mascotRoom: androidx.compose.ui.unit.Dp = 0.dp) {
    val extra = ScpdTheme.colors
    BoxWithConstraints(modifier) {
        // "Your community." is 15 characters of bold 34sp, about 9 sp each: shrink only on very narrow screens.
        val headline = MaterialTheme.typography.displaySmall
        val size = minOf(headline.fontSize.value, maxWidth.value / 9.4f)
        Column(verticalArrangement = Arrangement.spacedBy(ScpdTheme.spacing.space3)) {
            Text(
                "Your campus.\nYour community.", Modifier.semantics { heading() }.testTag("hero_headline"),
                style = headline.copy(fontSize = size.sp, lineHeight = (size * 1.12f).sp), color = extra.onHero, softWrap = false,
            )
            Text(
                "Find your people. Grow beyond the classroom.", Modifier.padding(end = mascotRoom),
                style = MaterialTheme.typography.bodyLarge, color = extra.onHero,
            )
        }
    }
}

@Composable
private fun EntryCanvas(expanded: Boolean, committee: Boolean = false, content: @Composable ColumnScope.() -> Unit) {
    BoxWithConstraints(Modifier.fillMaxSize()) {
        // Landscape phones and landscape tablets get two panes (audit 4.7): campus story on the left,
        // the form card on the right with its own scroll. Portrait keeps the stacked layout.
        if (maxWidth >= 600.dp && maxWidth > maxHeight) {
            TwoPaneEntry(expanded, committee, content)
        } else {
            StackedEntry(expanded, committee, content)
        }
    }
}

@Composable
private fun TwoPaneEntry(expanded: Boolean, committee: Boolean, content: @Composable ColumnScope.() -> Unit) {
    val spacing = ScpdTheme.spacing
    Box(Modifier.fillMaxSize()) {
        CampusBackground(Modifier.matchParentSize(), compact = !expanded, committee = committee)
        Row(
            Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing).padding(horizontal = spacing.gutter),
            horizontalArrangement = Arrangement.spacedBy(spacing.space8),
        ) {
            Column(
                Modifier.weight(1f).fillMaxHeight().verticalScroll(rememberScrollState()).padding(vertical = spacing.space5),
                verticalArrangement = Arrangement.spacedBy(spacing.space6),
            ) {
                BrandIdentities()
                if (expanded) HeroCopy()
            }
            Surface(
                color = MaterialTheme.colorScheme.surface, shape = MaterialTheme.shapes.extraLarge,
                modifier = Modifier.weight(1f).widthIn(max = 480.dp).fillMaxHeight().padding(vertical = spacing.space3),
            ) {
                Column(
                    Modifier.imePadding().verticalScroll(rememberScrollState()).padding(spacing.space5),
                    verticalArrangement = Arrangement.spacedBy(spacing.space4),
                    content = content,
                )
            }
        }
    }
}

@Composable
private fun StackedEntry(expanded: Boolean, committee: Boolean, content: @Composable ColumnScope.() -> Unit) {
    val spacing = ScpdTheme.spacing
    val statusInset = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val brandPadding = ((if (expanded) 63.dp else 49.dp) - statusInset).coerceAtLeast(spacing.space2)
    // Below the photo the canvas is the app background, not bare #CFD4D8 (audit 3.5).
    Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        CampusBackground(Modifier.fillMaxWidth().height(if (expanded) 387.dp else 356.dp), compact = !expanded, committee = committee)
        Column(
            // Status-bar inset sits outside the scroll, so content never scrolls up under the clock.
            Modifier.fillMaxSize().statusBarsPadding().imePadding().verticalScroll(rememberScrollState())
                .padding(start = spacing.gutter, end = spacing.gutter, top = brandPadding, bottom = spacing.space6)
                .navigationBarsPadding(),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Column(Modifier.widthIn(max = 480.dp).fillMaxWidth()) {
                BrandIdentities()
                if (expanded) {
                    Spacer(Modifier.height(spacing.space6))
                    // The headline gets the full width (it wrapped "community" when it shared a row with Gilbert);
                    // Gilbert stands beside the shorter line under it.
                    Box(Modifier.fillMaxWidth().heightIn(min = 178.dp).zIndex(1f), contentAlignment = Alignment.BottomStart) {
                        HeroCopy(Modifier.fillMaxWidth().padding(top = spacing.space8, bottom = spacing.space4), mascotRoom = 92.dp)
                        Image(
                            painterResource(R.drawable.gilbert), null,
                            // Same spot on the role picker and both sign-in screens: feet on the card's top edge (Figma v3).
                            Modifier.align(Alignment.BottomEnd).offset(y = 32.dp).size(88.dp),
                        )
                    }
                    Spacer(Modifier.height(spacing.space6))
                } else {
                    // Short phones drop the headline but keep Gilbert at full size, feet on the card's top edge.
                    Box(Modifier.fillMaxWidth().height(68.dp).zIndex(1f)) {
                        Image(
                            painterResource(R.drawable.gilbert), null,
                            Modifier.align(Alignment.BottomEnd).offset(y = 20.dp).requiredSize(88.dp),
                        )
                    }
                    Spacer(Modifier.height(spacing.space3))
                }
                Surface(color = MaterialTheme.colorScheme.surface, shape = MaterialTheme.shapes.extraLarge, modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(spacing.space5), verticalArrangement = Arrangement.spacedBy(spacing.space4), content = content)
                }
            }
        }
    }
}

@Composable
internal fun PasswordHelp(onBack: () -> Unit) {
    val spacing = ScpdTheme.spacing
    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).statusBarsPadding().navigationBarsPadding()) {
        CompactHeader("Password recovery", onBack)
        ReadableWidth {
            Column(Modifier.padding(spacing.gutter), verticalArrangement = Arrangement.spacedBy(spacing.space5)) {
                Text("Recover your university account", Modifier.semantics { heading() }, style = MaterialTheme.typography.headlineMedium)
                Text(
                    "Use the university account recovery service or contact the IT Service Desk.",
                    style = MaterialTheme.typography.bodyLarge,
                )
                SecondaryAction("Back", onClick = onBack)
            }
        }
    }
}

