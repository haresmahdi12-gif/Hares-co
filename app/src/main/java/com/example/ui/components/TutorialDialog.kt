package com.example.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.i18n.AppStrings

enum class TutorialSection(
    @DrawableRes val imageRes: Int,
    val titleSelector: (AppStrings) -> String,
    val bodySelector: (AppStrings) -> String
) {
    DASHBOARD(R.drawable.img_ledger_hero, { it.homeTitle }, { it.tutDashboardBody }),
    PEOPLE(R.drawable.img_tut_accounts, { it.peopleList }, { it.tutPeopleBody }),
    BALANCES(R.drawable.img_tut_balances, { it.balancesTitle }, { it.tutBalancesBody }),
    ACCOUNT_DETAILS(R.drawable.img_tut_balances, { it.accountDetailsTitle }, { it.tutAccountDetailsBody }),
    TRANSACTIONS(R.drawable.img_tut_deals, { it.transactionsCashbook }, { it.tutTransactionsBody }),
    VOUCHERS(R.drawable.img_tut_vouchers, { it.vouchersReceipts }, { it.tutVouchersBody }),
    INVOICES(R.drawable.img_tut_vouchers, { it.invoicesTitle }, { it.tutInvoicesBody }),
    BANK_CARDS(R.drawable.img_tut_accounts, { it.accountNumbers }, { it.tutBankCardsBody }),
    REPORTS(R.drawable.img_tut_balances, { it.pdfExcelReports }, { it.tutReportsBody }),
    PROFILE(R.drawable.img_tut_accounts, { it.profileTitle }, { it.tutProfileBody }),
    USERS(R.drawable.img_tut_accounts, { it.userManagement }, { it.tutUsersBody }),
    CLOUD_SYNC(R.drawable.img_tut_vouchers, { it.cloudSyncTitle }, { it.tutCloudSyncBody })
}

@Composable
fun FeatureTutorialDialog(
    section: TutorialSection,
    strings: AppStrings,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.AutoStories,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Column {
                    Text(
                        text = strings.tutorialTitlePrefix,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = section.titleSelector(strings),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Image(
                        painter = painterResource(id = section.imageRes),
                        contentDescription = section.titleSelector(strings),
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(168.dp)
                            .clip(RoundedCornerShape(18.dp))
                    )
                }

                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = section.bodySelector(strings),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(14.dp)
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onDismiss,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
                    .testTag("tutorial_got_it_button")
            ) {
                Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(strings.tutorialGotItLabel, fontWeight = FontWeight.Bold)
            }
        }
    )
}
