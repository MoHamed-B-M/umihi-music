package ca.ilianokokoro.umihi.music.ui.components.bottomsheet

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.material3.rememberSliderState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import ca.ilianokokoro.umihi.music.R
import ca.ilianokokoro.umihi.music.core.Constants
import ca.ilianokokoro.umihi.music.ui.components.SheetHeader
import ca.ilianokokoro.umihi.music.ui.icons.grid_view
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MiniPlayerCornerRadiusBottomSheet(
    initialRadius: Int,
    onConfirm: (Int) -> Unit,
) {
    val min = Constants.Ui.MiniPlayer.MIN_CORNER_RADIUS
    val max = Constants.Ui.MiniPlayer.MAX_CORNER_RADIUS
    val step = Constants.Ui.MiniPlayer.CORNER_RADIUS_STEP
    val stepCount = (max - min) / step

    val sliderState = rememberSliderState(
        value = initialRadius.coerceIn(min, max).toFloat(),
        trackRange = min.toFloat()..max.toFloat(),
        steps = stepCount - 1,
    )
    val currentValue = ((sliderState.value - min) / step).roundToInt()
        .coerceIn(0, stepCount) * step + min

    ModalBottomSheet(
        onDismissRequest = { onConfirm(currentValue) },
        sheetState = rememberBottomSheetState(
            initialValue = SheetValue.Hidden,
            enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded),
        ),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 24.dp, end = 24.dp, top = 16.dp, bottom = 40.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(end = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                SheetHeader(
                    icon = grid_view,
                    title = stringResource(R.string.mini_player_corner_radius_title),
                    modifier = Modifier.weight(1f),
                )
                Text(
                    text = stringResource(R.string.mini_player_corner_radius_dp, currentValue),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.primary,
                )
            }

            val haptic = LocalHapticFeedback.current

            Slider(
                state = sliderState,
                onValueChange = { newValue ->
                    val snapped = ((newValue - min) / step).roundToInt()
                        .coerceIn(0, stepCount) * step + min
                    val snappedFloat = snapped.toFloat()
                    if (snappedFloat != sliderState.value) {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    }
                    sliderState.value = snappedFloat
                },
                modifier = Modifier.fillMaxWidth(),
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = stringResource(R.string.mini_player_corner_radius_dp, min),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    text = stringResource(R.string.mini_player_corner_radius_dp, max),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}
