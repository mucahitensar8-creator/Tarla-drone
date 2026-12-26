package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.SimulatorExporter
import com.example.ui.theme.ForestDeep
import com.example.ui.theme.ForestPanelBorder
import com.example.ui.theme.ForestSurface
import com.example.ui.theme.InkDark
import com.example.ui.theme.MeadowGreen
import com.example.ui.theme.ParchmentText
import com.example.ui.theme.SageMuted
import com.example.ui.theme.VisorSky
import com.example.ui.theme.WheatGold

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExportBottomSheet(
  fileName: String = SimulatorExporter.ASSET_FILE_NAME,
  onDismiss: () -> Unit,
  onSaveToDownloads: () -> Unit,
  onCopyPythonScript: () -> Unit,
  onShareHtml: () -> Unit,
) {
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = sheetState,
    containerColor = ForestSurface,
    contentColor = ParchmentText,
    shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .verticalScroll(rememberScrollState())
        .navigationBarsPadding()
        .padding(horizontal = 20.dp)
        .padding(bottom = 24.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Text(
        text = stringResource(R.string.export_sheet_title),
        style = MaterialTheme.typography.titleLarge,
        color = ParchmentText,
      )
      Text(
        text = stringResource(R.string.export_sheet_subtitle),
        style = MaterialTheme.typography.bodyMedium,
        color = SageMuted,
      )

      Button(
        onClick = onSaveToDownloads,
        shape = RoundedCornerShape(16.dp),
        colors = ButtonDefaults.buttonColors(
          containerColor = MeadowGreen,
          contentColor = ParchmentText,
        ),
        modifier = Modifier
          .fillMaxWidth()
          .height(52.dp)
          .testTag("save_html_button"),
      ) {
        Icon(
          imageVector = Icons.Outlined.Download,
          contentDescription = stringResource(R.string.cd_download_icon),
          modifier = Modifier.size(20.dp),
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
          text = stringResource(R.string.export_save_html),
          style = MaterialTheme.typography.labelLarge,
        )
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Button(
          onClick = onCopyPythonScript,
          shape = RoundedCornerShape(16.dp),
          colors = ButtonDefaults.buttonColors(
            containerColor = WheatGold,
            contentColor = InkDark,
          ),
          modifier = Modifier
            .weight(1f)
            .height(50.dp)
            .testTag("copy_python_button"),
        ) {
          Icon(
            imageVector = Icons.Outlined.ContentCopy,
            contentDescription = stringResource(R.string.cd_copy_icon),
            modifier = Modifier.size(18.dp),
          )
          Spacer(modifier = Modifier.width(6.dp))
          Text(
            text = "Pydroid 3",
            style = MaterialTheme.typography.labelLarge,
          )
        }

        OutlinedButton(
          onClick = onShareHtml,
          shape = RoundedCornerShape(16.dp),
          border = BorderStroke(1.dp, ForestPanelBorder),
          modifier = Modifier
            .weight(1f)
            .height(50.dp)
            .testTag("share_html_button"),
        ) {
          Icon(
            imageVector = Icons.Outlined.Share,
            contentDescription = stringResource(R.string.cd_share_icon),
            tint = VisorSky,
            modifier = Modifier.size(18.dp),
          )
          Spacer(modifier = Modifier.width(6.dp))
          Text(
            text = "Paylaş",
            style = MaterialTheme.typography.labelLarge,
            color = ParchmentText,
          )
        }
      }

      Spacer(modifier = Modifier.height(4.dp))

      Text(
        text = stringResource(R.string.export_py_section_title),
        style = MaterialTheme.typography.titleMedium,
        color = WheatGold,
      )
      Text(
        text = stringResource(R.string.export_py_desc_dynamic, fileName),
        style = MaterialTheme.typography.bodyMedium,
        color = SageMuted,
      )

      Surface(
        shape = RoundedCornerShape(16.dp),
        color = ForestDeep,
        border = BorderStroke(1.dp, ForestPanelBorder),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Row(
          modifier = Modifier
            .horizontalScroll(rememberScrollState())
            .padding(14.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            text = SimulatorExporter.buildPydroidPreview(fileName),
            style = MaterialTheme.typography.labelSmall,
            color = VisorSky,
          )
        }
      }
    }
  }
}
