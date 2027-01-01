package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.UserSession
import com.example.ui.theme.Amber400
import com.example.ui.theme.Emerald400
import com.example.ui.theme.Purple200
import com.example.ui.theme.Purple700
import com.example.ui.theme.Rose500
import com.example.ui.theme.Rose600
import com.example.ui.theme.Slate950

/**
 * Exclusive Developer & Faculty Command Panel displayed at the top of the Developer Window.
 * Provides instant access to Mock Test Authoring, Live Class Broadcast Studio, Teacher Approvals,
 * and System Backups — while keeping all standard student exam folders accessible right below.
 */
@Composable
fun DeveloperStudioPanel(
  currentUser: UserSession?,
  totalMocks: Int,
  pendingApprovalsCount: Int,
  isLiveBroadcasting: Boolean,
  onAddMockTest: () -> Unit,
  onTakeLiveClass: () -> Unit,
  onOpenApprovals: () -> Unit,
  onOpenSecurityCenter: () -> Unit,
  pendingOrdersCount: Int = 0,
  onOpenCourseManager: () -> Unit = {},
  onOpenPaymentSettings: () -> Unit = {},
  modifier: Modifier = Modifier
) {
  Card(
    modifier = modifier
      .fillMaxWidth()
      .clip(RoundedCornerShape(24.dp))
      .border(1.5.dp, Amber400.copy(alpha = 0.65f), RoundedCornerShape(24.dp))
      .testTag("developer_studio_panel"),
    shape = RoundedCornerShape(24.dp),
    colors = CardDefaults.cardColors(containerColor = Color.Transparent),
    elevation = CardDefaults.cardElevation(defaultElevation = 8.dp)
  ) {
    Box(
      modifier = Modifier
        .fillMaxWidth()
        .background(
          Brush.linearGradient(
            colors = listOf(Color(0xFF140B2D), Color(0xFF241254), Color(0xFF0F172A))
          )
        )
        .padding(18.dp)
    ) {
      Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(14.dp)
      ) {
        // Executive Badge Row
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically
        ) {
          Box(
            modifier = Modifier
              .clip(RoundedCornerShape(8.dp))
              .background(Amber400)
              .padding(horizontal = 9.dp, vertical = 4.dp)
          ) {
            Text(
              text = "👑 DEVELOPER & TEACHING STUDIO",
              color = Slate950,
              fontSize = 10.sp,
              fontWeight = FontWeight.Black,
              letterSpacing = 0.5.sp
            )
          }

          Box(
            modifier = Modifier
              .clip(RoundedCornerShape(100.dp))
              .background(if (isLiveBroadcasting) Rose600 else Color(0xFF1E293B))
              .border(
                1.dp,
                if (isLiveBroadcasting) Rose500 else Emerald400.copy(alpha = 0.6f),
                RoundedCornerShape(100.dp)
              )
              .padding(horizontal = 8.dp, vertical = 4.dp)
          ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
              Box(
                modifier = Modifier
                  .size(6.dp)
                  .clip(CircleShape)
                  .background(if (isLiveBroadcasting) Color.White else Emerald400)
              )
              Spacer(modifier = Modifier.width(5.dp))
              Text(
                text = if (isLiveBroadcasting) "ON AIR" else "MASTER ACCESS",
                color = Color.White,
                fontSize = 9.sp,
                fontWeight = FontWeight.Black
              )
            }
          }
        }

        // Developer Identity Title
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
          Text(
            text = "Welcome, ${currentUser?.name ?: "Hemanand Hans"}",
            color = Color.White,
            fontSize = 19.sp,
            fontWeight = FontWeight.Black,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
          )
          Text(
            text = "${currentUser?.district ?: "Kalahandi"} • Exclusive Owner Window (Add Mocks, Take Live Classes & Manage Portal)",
            color = Purple200,
            fontSize = 11.sp,
            lineHeight = 15.sp
          )
        }

        // Primary Studio Actions: Add Mock Test & Take Live Class
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
          // 1. Add Mock Test Card
          Box(
            modifier = Modifier
              .weight(1f)
              .heightIn(min = 96.dp)
              .clip(RoundedCornerShape(16.dp))
              .background(
                Brush.linearGradient(
                  colors = listOf(Color(0xFF4C1D95), Color(0xFF6D28D9))
                )
              )
              .border(1.dp, Purple200.copy(alpha = 0.45f), RoundedCornerShape(16.dp))
              .clickable { onAddMockTest() }
              .padding(12.dp)
              .testTag("developer_quick_add_mock_btn")
          ) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
              ) {
                Text("➕", fontSize = 20.sp)
                Text(
                  text = "AUTHOR",
                  color = Amber400,
                  fontSize = 9.sp,
                  fontWeight = FontWeight.Black
                )
              }
              Text(
                text = "Add Mock Test",
                color = Color.White,
                fontSize = 14.sp,
                fontWeight = FontWeight.Black
              )
              Text(
                text = "Publish new exam to any Odisha folder",
                color = Purple200,
                fontSize = 10.sp,
                lineHeight = 13.sp
              )
            }
          }

          // 2. Take Live Class Card
          Box(
            modifier = Modifier
              .weight(1f)
              .heightIn(min = 96.dp)
              .clip(RoundedCornerShape(16.dp))
              .background(
                Brush.linearGradient(
                  colors = if (isLiveBroadcasting) {
                    listOf(Color(0xFF9F1239), Color(0xFFE11D48))
                  } else {
                    listOf(Color(0xFF7C2D12), Color(0xFFD97706))
                  }
                )
              )
              .border(1.dp, Amber400.copy(alpha = 0.7f), RoundedCornerShape(16.dp))
              .clickable { onTakeLiveClass() }
              .padding(12.dp)
              .testTag("developer_quick_go_live_btn")
          ) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
              ) {
                Text("🎥", fontSize = 20.sp)
                Text(
                  text = if (isLiveBroadcasting) "● LIVE" else "HOST",
                  color = Color.White,
                  fontSize = 9.sp,
                  fontWeight = FontWeight.Black
                )
              }
              Text(
                text = if (isLiveBroadcasting) "Resume Live Class" else "Take Live Class",
                color = Color.White,
                fontSize = 14.sp,
                fontWeight = FontWeight.Black
              )
              Text(
                text = "Go Live • Whiteboard • Mic & Cam Studio",
                color = Color(0xFFFEF3C7),
                fontSize = 10.sp,
                lineHeight = 13.sp
              )
            }
          }
        }

        // Courses, Fees, Discounts & Payment Settings Strip
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
          Box(
            modifier = Modifier
              .weight(1.15f)
              .heightIn(min = 56.dp)
              .clip(RoundedCornerShape(14.dp))
              .background(
                Brush.horizontalGradient(
                  colors = listOf(Color(0xFF064E3B), Color(0xFF047857))
                )
              )
              .border(1.dp, Emerald400.copy(alpha = 0.65f), RoundedCornerShape(14.dp))
              .clickable { onOpenCourseManager() }
              .padding(horizontal = 12.dp, vertical = 10.dp)
              .testTag("developer_course_manager_btn")
          ) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically
            ) {
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = "💳 Courses & Orders",
                  color = Color.White,
                  fontSize = 12.sp,
                  fontWeight = FontWeight.Black,
                  maxLines = 1
                )
                Text(
                  text = "Fees, discounts & coupons",
                  color = Color(0xFFD1FAE5),
                  fontSize = 9.5.sp,
                  maxLines = 1
                )
              }
              if (pendingOrdersCount > 0) {
                Box(
                  modifier = Modifier
                    .clip(RoundedCornerShape(100.dp))
                    .background(Amber400)
                    .padding(horizontal = 6.dp, vertical = 3.dp)
                ) {
                  Text(
                    text = "$pendingOrdersCount",
                    color = Slate950,
                    fontSize = 9.5.sp,
                    fontWeight = FontWeight.Black
                  )
                }
              }
            }
          }

          Box(
            modifier = Modifier
              .weight(0.95f)
              .heightIn(min = 56.dp)
              .clip(RoundedCornerShape(14.dp))
              .background(Color(0xFF0F2942))
              .border(1.dp, Amber400.copy(alpha = 0.75f), RoundedCornerShape(14.dp))
              .clickable { onOpenPaymentSettings() }
              .padding(horizontal = 10.dp, vertical = 10.dp)
              .testTag("developer_payment_settings_btn")
          ) {
            Column(verticalArrangement = Arrangement.Center) {
              Text(
                text = "⚙️ Payment Settings",
                color = Amber400,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.Black,
                maxLines = 1
              )
              Text(
                text = "Set UPI ID & rules",
                color = Color(0xFFBAE6FD),
                fontSize = 9.5.sp,
                maxLines = 1
              )
            }
          }
        }

        // Secondary Admin Operations Strip
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
          Box(
            modifier = Modifier
              .weight(1f)
              .heightIn(min = 48.dp)
              .clip(RoundedCornerShape(12.dp))
              .background(Color.White.copy(alpha = 0.08f))
              .border(1.dp, Color.White.copy(alpha = 0.16f), RoundedCornerShape(12.dp))
              .clickable { onOpenApprovals() }
              .padding(horizontal = 10.dp, vertical = 8.dp)
              .testTag("developer_approvals_btn"),
            contentAlignment = Alignment.Center
          ) {
            Text(
              text = if (pendingApprovalsCount > 0) "📋 Approvals ($pendingApprovalsCount)" else "📋 Approvals",
              color = if (pendingApprovalsCount > 0) Amber400 else Color.White,
              fontSize = 11.sp,
              fontWeight = FontWeight.Bold,
              maxLines = 1
            )
          }

          Box(
            modifier = Modifier
              .weight(1f)
              .heightIn(min = 48.dp)
              .clip(RoundedCornerShape(12.dp))
              .background(Color.White.copy(alpha = 0.08f))
              .border(1.dp, Color.White.copy(alpha = 0.16f), RoundedCornerShape(12.dp))
              .clickable { onOpenSecurityCenter() }
              .padding(horizontal = 10.dp, vertical = 8.dp)
              .testTag("developer_security_btn"),
            contentAlignment = Alignment.Center
          ) {
            Text(
              text = "🛡️ Backups & Audit",
              color = Color.White,
              fontSize = 11.sp,
              fontWeight = FontWeight.Bold,
              maxLines = 1
            )
          }

          Box(
            modifier = Modifier
              .heightIn(min = 48.dp)
              .clip(RoundedCornerShape(12.dp))
              .background(Purple700.copy(alpha = 0.45f))
              .border(1.dp, Purple200.copy(alpha = 0.25f), RoundedCornerShape(12.dp))
              .padding(horizontal = 10.dp, vertical = 8.dp),
            contentAlignment = Alignment.Center
          ) {
            Text(
              text = "📝 $totalMocks",
              color = Color.White,
              fontSize = 11.sp,
              fontWeight = FontWeight.Black
            )
          }
        }
      }
    }
  }
}
