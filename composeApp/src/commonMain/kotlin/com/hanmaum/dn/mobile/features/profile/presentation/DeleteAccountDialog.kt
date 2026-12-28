package com.hanmaum.dn.mobile.features.profile.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.window.Dialog
import com.hanmaum.dn.mobile.core.i18n.LocalStrings
import com.hanmaum.dn.mobile.core.presentation.components.DnTintedButton
import com.hanmaum.dn.mobile.core.presentation.icons.DnIcons
import com.hanmaum.dn.mobile.core.presentation.theme.AppSpacing
import com.hanmaum.dn.mobile.core.presentation.theme.ConsentLayout
import com.hanmaum.dn.mobile.core.presentation.theme.DnCardShape
import com.hanmaum.dn.mobile.core.presentation.theme.DnInnerShape
import com.hanmaum.dn.mobile.core.presentation.theme.DnTheme
import com.hanmaum.dn.mobile.core.presentation.theme.typography
import com.hanmaum.dn.mobile.features.consent.presentation.ConsentNotice
import com.hanmaum.dn.mobile.features.member.domain.repository.AccountDeletionFailure

/** First what deleting means, then the last question; both in the look of the consent dialog. */
@Composable
internal fun DeleteAccountDialog(
    state: DeleteAccountUiState,
    onProceed: () -> Unit,
    onConfirm: () -> Unit,
    onCancel: () -> Unit,
) {
    if (state.step == DeleteAccountStep.IDLE || state.step == DeleteAccountStep.DELETED) return
    val strings = LocalStrings.current
    val c = DnTheme.colors
    val explaining = state.step == DeleteAccountStep.EXPLAIN
    // While the request runs, onCancel does nothing, so back and outside taps keep the dialog.
    Dialog(onDismissRequest = onCancel) {
        Column(
            Modifier.fillMaxWidth().clip(DnCardShape).background(c.surface)
                .verticalScroll(rememberScrollState()).padding(AppSpacing.lg),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(AppSpacing.md),
        ) {
            Box(
                Modifier.size(ConsentLayout.dialogIcon).clip(DnInnerShape).background(c.redDim),
                contentAlignment = Alignment.Center,
            ) { Icon(DnIcons.AlertTriangle, null, tint = c.red, modifier = Modifier.size(ConsentLayout.checkbox)) }
            Text(
                if (explaining) strings.deleteAccountTitle else strings.deleteAccountConfirmTitle,
                style = DnTheme.typography.headline, color = c.textPrimary, textAlign = TextAlign.Center,
            )
            Text(
                if (explaining) strings.deleteAccountBody else strings.deleteAccountConfirmBody,
                style = DnTheme.typography.caption, color = c.textSecondary,
                textAlign = if (explaining) TextAlign.Start else TextAlign.Center,
            )
            state.failure?.let { failure ->
                ConsentNotice(
                    when (failure) {
                        AccountDeletionFailure.UNCONFIRMED -> strings.deleteAccountUnconfirmed
                        AccountDeletionFailure.REFUSED -> strings.deleteAccountRefused
                    },
                    error = true,
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(AppSpacing.sm)) {
                DnTintedButton(
                    strings.cancel, onCancel, Modifier.weight(1f), tint = c.textPrimary,
                    container = c.surface2, enabled = !state.isBusy, showBorder = false,
                )
                DnTintedButton(
                    when {
                        explaining -> strings.deleteAccountContinue
                        state.isBusy -> strings.deleteAccountDeleting
                        else -> strings.deleteAccountConfirm
                    },
                    if (explaining) onProceed else onConfirm,
                    Modifier.weight(1f), enabled = !state.isBusy, showBorder = false,
                )
            }
        }
    }
}
