package echo.music.iad1tya.ui.screens.equalizer.axion

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import echo.music.iad1tya.R
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

/** Gain band disimpan sebagai dB * 50 (format lama tetap sama), jadi 1 dB = 50 unit. */
internal const val EQ_UNITS_PER_DB = 50f

internal const val EQ_BAND_MAX_DB = 12f
internal const val EQ_PREAMP_MIN_DB = -24f
internal const val EQ_PREAMP_MAX_DB = 12f

/** "+3.5", "-2.0", "0.0" */
internal fun formatDb(db: Float): String =
  if (abs(db) < 0.05f) "0.0" else String.format(Locale.US, "%+.1f", db)

/** Untuk isi kolom ketik, tanpa tanda plus: "3.5", "-2.0", "0.0" */
private fun plainDb(db: Float): String =
  if (abs(db) < 0.05f) "0.0" else String.format(Locale.US, "%.1f", db)

/** Terima titik atau koma sebagai desimal. null kalau bukan angka yang valid. */
internal fun parseDb(raw: String): Float? {
  val s = raw.trim().replace(',', '.')
  if (s.isEmpty()) return null
  val v = s.toFloatOrNull() ?: return null
  return if (v.isFinite()) v else null
}

/** Kotak angka dB yang bisa diketuk untuk mengetik nilai manual. */
@Composable
internal fun DbValueChip(
  valueDb: Float,
  enabled: Boolean,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
  chipWidth: Dp = 52.dp,
) {
  Surface(
    onClick = onClick,
    enabled = enabled,
    modifier = modifier.width(chipWidth),
    shape = RoundedCornerShape(8.dp),
    color = MaterialTheme.colorScheme.surfaceContainerHighest,
  ) {
    Text(
      text = formatDb(valueDb),
      style = MaterialTheme.typography.labelSmall,
      color = if (enabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
      textAlign = TextAlign.Center,
      maxLines = 1,
      modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 5.dp),
    )
  }
}

/** Dialog ketik angka dB. Hasil dibulatkan ke 0.1 dB dan harus berada di [minDb, maxDb]. */
@Composable
internal fun DbInputDialog(
  title: String,
  initialDb: Float,
  minDb: Float,
  maxDb: Float,
  onDismiss: () -> Unit,
  onConfirm: (Float) -> Unit,
) {
  val initialText = plainDb(initialDb)
  var field by remember {
    mutableStateOf(TextFieldValue(initialText, TextRange(0, initialText.length)))
  }
  val focusRequester = remember { FocusRequester() }
  val parsed = parseDb(field.text)
  val valid = parsed != null && parsed >= minDb && parsed <= maxDb

  LaunchedEffect(Unit) { focusRequester.requestFocus() }

  fun submit() {
    val v = parsed
    if (v != null && valid) onConfirm((v * 10f).roundToInt() / 10f)
  }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text(title) },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        OutlinedTextField(
          value = field,
          onValueChange = { v ->
            val cleaned =
              v.text
                .filter { it.isDigit() || it == '.' || it == ',' || it == '-' || it == '+' }
                .take(8)
            field = v.copy(text = cleaned)
          },
          singleLine = true,
          isError = field.text.isNotEmpty() && !valid,
          suffix = { Text("dB") },
          supportingText = {
            Text(stringResource(R.string.eq_mod_range, formatDb(minDb), formatDb(maxDb)))
          },
          keyboardOptions =
            KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Done),
          keyboardActions = KeyboardActions(onDone = { submit() }),
          modifier = Modifier.fillMaxWidth().focusRequester(focusRequester),
        )
        // Keyboard desimal di banyak HP tidak punya tombol minus, jadi sediakan tombol tukar tanda.
        TextButton(
          onClick = {
            val t = field.text
            val flipped = if (t.startsWith("-")) t.drop(1) else "-" + t.removePrefix("+")
            field = TextFieldValue(flipped, TextRange(flipped.length))
          }
        ) {
          Text("+ / −")
        }
      }
    },
    confirmButton = { TextButton(onClick = { submit() }, enabled = valid) { Text(stringResource(android.R.string.ok)) } },
    dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(android.R.string.cancel)) } },
  )
}

/** Kontrol preamp: slider + angka dB yang bisa diketik. Berlaku untuk mode Simple dan Advanced. */
@Composable
internal fun PreampControl(
  preampDb: Float,
  enabled: Boolean,
  onPreampChange: (Float) -> Unit,
  modifier: Modifier = Modifier,
) {
  var showDialog by remember { mutableStateOf(false) }

  Column(
    modifier =
      modifier
        .fillMaxWidth()
        .clip(MaterialTheme.shapes.extraLarge)
        .background(MaterialTheme.colorScheme.surfaceContainerLow)
        .padding(horizontal = 16.dp, vertical = 12.dp),
    verticalArrangement = Arrangement.spacedBy(2.dp),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = stringResource(R.string.eq_mod_preamp),
          style = MaterialTheme.typography.titleMedium,
        )
        Text(
          text = stringResource(R.string.eq_mod_preamp_hint),
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
      DbValueChip(
        valueDb = preampDb,
        enabled = enabled,
        onClick = { showDialog = true },
        chipWidth = 64.dp,
      )
    }
    Slider(
      value = preampDb,
      onValueChange = onPreampChange,
      valueRange = EQ_PREAMP_MIN_DB..EQ_PREAMP_MAX_DB,
      enabled = enabled,
    )
  }

  if (showDialog) {
    DbInputDialog(
      title = stringResource(R.string.eq_mod_preamp),
      initialDb = preampDb,
      minDb = EQ_PREAMP_MIN_DB,
      maxDb = EQ_PREAMP_MAX_DB,
      onDismiss = { showDialog = false },
      onConfirm = {
        onPreampChange(it)
        showDialog = false
      },
    )
  }
}
