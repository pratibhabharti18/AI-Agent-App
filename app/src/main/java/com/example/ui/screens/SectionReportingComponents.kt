package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.TableChart
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.export.SectionReportEngine
import com.example.data.model.ReportSectionKind
import com.example.ui.viewmodel.HerEraDataSnapshot
import com.example.ui.viewmodel.HerEraUiExtras
import com.example.ui.viewmodel.HerEraViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private const val MIME_PDF = "application/pdf"
private const val MIME_XLSX = "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SectionReportsAndMonthlyCard(
    section: ReportSectionKind,
    snapshot: HerEraDataSnapshot,
    extras: HerEraUiExtras,
    viewModel: HerEraViewModel,
    initiallyExpanded: Boolean = true
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val currentMonth = remember { SectionReportEngine.currentMonthStr() }
    var selectedMonth by remember { mutableStateOf(currentMonth) }
    var exportBusy by remember { mutableStateOf(false) }

    val reportData = remember(section, selectedMonth, snapshot) {
        SectionReportEngine.buildSectionReportData(section, selectedMonth, snapshot)
    }
    val aiReport = extras.monthlyReports["${section.name}_$selectedMonth"]

    val pdfSaveLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument(MIME_PDF)
    ) { uri ->
        if (uri != null) {
            scope.launch {
                exportBusy = true
                runCatching {
                    withContext(Dispatchers.IO) {
                        context.contentResolver.openOutputStream(uri)?.use { out ->
                            SectionReportEngine.writePdfReport(out, reportData, aiReport)
                        } ?: error("Could not open output stream")
                    }
                }.onSuccess {
                    viewModel.showStatusMessage("PDF report saved for ${section.title} ($selectedMonth).")
                }.onFailure { err ->
                    viewModel.showErrorMessage(err.localizedMessage ?: "Failed to export PDF report.")
                }
                exportBusy = false
            }
        }
    }

    val excelSaveLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument(MIME_XLSX)
    ) { uri ->
        if (uri != null) {
            scope.launch {
                exportBusy = true
                runCatching {
                    withContext(Dispatchers.IO) {
                        context.contentResolver.openOutputStream(uri)?.use { out ->
                            SectionReportEngine.writeExcelWorkbook(out, reportData, aiReport)
                        } ?: error("Could not open output stream")
                    }
                }.onSuccess {
                    viewModel.showStatusMessage("Excel (.xlsx) report saved for ${section.title} ($selectedMonth).")
                }.onFailure { err ->
                    viewModel.showErrorMessage(err.localizedMessage ?: "Failed to export Excel report.")
                }
                exportBusy = false
            }
        }
    }

    EditorialCard(containerColor = MaterialTheme.colorScheme.surface) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                Icon(
                    imageVector = Icons.Filled.Analytics,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.width(8.dp))
                Column {
                    Text(
                        text = "MONTHLY ANALYSIS & EXPORTS",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.secondary
                    )
                    Text(
                        text = "${section.title} Report",
                        style = MaterialTheme.typography.headlineMedium
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Month selector bar
        Surface(
            shape = MaterialTheme.shapes.medium,
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = { selectedMonth = SectionReportEngine.shiftMonth(selectedMonth, -1) },
                    modifier = Modifier.testTag("report_prev_month_${section.fileSlug}")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                        contentDescription = "Previous month"
                    )
                }
                Text(
                    text = reportData.monthDisplay,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
                IconButton(
                    onClick = {
                        val next = SectionReportEngine.shiftMonth(selectedMonth, 1)
                        if (next <= currentMonth) selectedMonth = next
                    },
                    enabled = selectedMonth < currentMonth,
                    modifier = Modifier.testTag("report_next_month_${section.fileSlug}")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = "Next month"
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Monthly KPI Grid
        reportData.metrics.chunked(2).forEach { pair ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                pair.forEach { metric ->
                    KpiTile(
                        label = metric.label,
                        value = metric.value,
                        modifier = Modifier.weight(1f)
                    )
                }
                if (pair.size == 1) {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
        }

        // PDF & Excel Export Actions (Save to Device + Quick Share)
        Text(
            text = "Download or Share Report (${reportData.tableRows.size} records)",
            style = MaterialTheme.typography.labelLarge
        )
        Spacer(modifier = Modifier.height(8.dp))
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedButton(
                onClick = {
                    pdfSaveLauncher.launch("HER_ERA_${section.fileSlug}_$selectedMonth.pdf")
                },
                enabled = !exportBusy,
                modifier = Modifier.testTag("export_pdf_${section.fileSlug}")
            ) {
                Icon(Icons.Filled.PictureAsPdf, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("PDF Report")
            }

            IconButton(
                onClick = {
                    scope.launch {
                        exportBusy = true
                        runCatching {
                            withContext(Dispatchers.IO) {
                                SectionReportEngine.shareGeneratedFile(
                                    context = context,
                                    fileName = "HER_ERA_${section.fileSlug}_$selectedMonth.pdf",
                                    mimeType = MIME_PDF
                                ) { out ->
                                    SectionReportEngine.writePdfReport(out, reportData, aiReport)
                                }
                            }
                        }.onFailure { err ->
                            viewModel.showErrorMessage(err.localizedMessage ?: "Failed to share PDF.")
                        }
                        exportBusy = false
                    }
                },
                enabled = !exportBusy,
                modifier = Modifier.testTag("share_pdf_${section.fileSlug}")
            ) {
                Icon(Icons.Filled.Share, contentDescription = "Share PDF report")
            }

            OutlinedButton(
                onClick = {
                    excelSaveLauncher.launch("HER_ERA_${section.fileSlug}_$selectedMonth.xlsx")
                },
                enabled = !exportBusy,
                modifier = Modifier.testTag("export_excel_${section.fileSlug}")
            ) {
                Icon(Icons.Filled.TableChart, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Excel (.xlsx)")
            }

            IconButton(
                onClick = {
                    scope.launch {
                        exportBusy = true
                        runCatching {
                            withContext(Dispatchers.IO) {
                                SectionReportEngine.shareGeneratedFile(
                                    context = context,
                                    fileName = "HER_ERA_${section.fileSlug}_$selectedMonth.xlsx",
                                    mimeType = MIME_XLSX
                                ) { out ->
                                    SectionReportEngine.writeExcelWorkbook(out, reportData, aiReport)
                                }
                            }
                        }.onFailure { err ->
                            viewModel.showErrorMessage(err.localizedMessage ?: "Failed to share Excel workbook.")
                        }
                        exportBusy = false
                    }
                },
                enabled = !exportBusy,
                modifier = Modifier.testTag("share_excel_${section.fileSlug}")
            ) {
                Icon(Icons.Filled.Share, contentDescription = "Share Excel report")
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        Button(
            onClick = {
                viewModel.generateMonthlySectionReport(section, selectedMonth, snapshot)
            },
            enabled = !extras.aiBusy,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("monthly_ai_report_${section.fileSlug}")
        ) {
            if (extras.aiBusy) {
                CircularProgressIndicator(
                    modifier = Modifier.size(16.dp),
                    strokeWidth = 2.dp,
                    color = MaterialTheme.colorScheme.onPrimary
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text("Generating Monthly Analysis...")
            } else {
                Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Generate AI Monthly Analysis (${reportData.monthDisplay})")
            }
        }

        if (aiReport != null && initiallyExpanded) {
            Spacer(modifier = Modifier.height(12.dp))
            Surface(
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = aiReport.headline,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = aiReport.executiveSummary,
                        style = MaterialTheme.typography.bodySmall
                    )
                    if (aiReport.winsAndStrengths.isNotEmpty()) {
                        Text("Wins & Strengths", style = MaterialTheme.typography.labelLarge)
                        aiReport.winsAndStrengths.forEach {
                            Text("• $it", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                    if (aiReport.keyTrends.isNotEmpty()) {
                        Text("Observed Patterns", style = MaterialTheme.typography.labelLarge)
                        aiReport.keyTrends.forEach {
                            Text("• $it", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                    if (aiReport.focusAdjustments.isNotEmpty()) {
                        Text("Refinements", style = MaterialTheme.typography.labelLarge)
                        aiReport.focusAdjustments.forEach {
                            Text("• $it", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                    if (aiReport.nextMonthPriorities.isNotEmpty()) {
                        Text("Next Month Priorities", style = MaterialTheme.typography.labelLarge)
                        aiReport.nextMonthPriorities.forEach {
                            Text("• $it", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                    if (aiReport.gentleNote.isNotBlank()) {
                        Text(
                            text = aiReport.gentleNote,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.secondary
                        )
                    }
                }
            }
        }
    }
}
