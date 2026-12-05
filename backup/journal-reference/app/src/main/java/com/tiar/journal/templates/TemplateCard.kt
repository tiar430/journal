package com.tiar.journal.templates

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tiar.journal.designsystem.JournalTheme
import com.tiar.journal.designsystem.PageBackground
import com.tiar.journal.designsystem.Pressable
import com.tiar.journal.designsystem.SerifText
import com.tiar.journal.designsystem.Space
import com.tiar.journal.designsystem.pagePattern
import com.tiar.journal.designsystem.pageTint
import java.time.LocalDate

// The card for one template, with its page title and first 5 blocks filled in for today.
@Composable
internal fun TemplateCard(template: Template, today: LocalDate, onClick: () -> Unit) {
    TemplateCard(
        title = template.title,
        description = template.description,
        background = template.background,
        pageTitle = Placeholders.fill(template.pageTitle, today, template.prompts).ifBlank { template.title },
        blocks = template.blocks.take(5).map { it to Placeholders.fill(it.text.orEmpty(), today, template.prompts) },
        onClick = onClick,
    )
}

// A card with a small sheet of the template's paper on top, then its name and what it is for.
@Composable
internal fun TemplateCard(
    title: String,
    description: String,
    background: PageBackground,
    pageTitle: String,
    blocks: List<Pair<BlockSpec, String>>,
    onClick: () -> Unit,
) {
    val colors = JournalTheme.colors
    val type = JournalTheme.type
    val shape = RoundedCornerShape(20.dp)
    Pressable(onClick = onClick, modifier = Modifier.fillMaxWidth().semantics { contentDescription = title }) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .shadow(elevation = 6.dp, shape = shape, ambientColor = colors.shadow, spotColor = colors.shadow)
                .clip(shape)
                .background(colors.paperRaised),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(156.dp)
                    .background(colors.paper)
                    .pageTint(background, colors)
                    .pagePattern(background, colors, step = 14.dp)
                    .padding(horizontal = Space.lg, vertical = Space.md),
                verticalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                BasicText(
                    pageTitle,
                    style = type.title.copy(color = colors.ink, fontSize = 17.sp, fontFamily = SerifText),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                blocks.forEach { (spec, text) -> MiniBlock(spec, text) }
            }
            Column(Modifier.padding(horizontal = Space.lg, vertical = Space.md)) {
                BasicText(title, style = type.title.copy(color = colors.ink), maxLines = 1, overflow = TextOverflow.Ellipsis)
                Spacer(Modifier.height(2.dp))
                BasicText(
                    description,
                    style = type.caption.copy(color = colors.inkSoft),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

// One block drawn small: words where the template has words, a faint line where you will write.
@Composable
private fun MiniBlock(spec: BlockSpec, text: String) {
    val colors = JournalTheme.colors
    val small = JournalTheme.type.caption.copy(color = colors.inkSoft, fontSize = 11.sp, lineHeight = 14.sp)
    when (spec) {
        is BlockSpec.Heading -> BasicText(
            text,
            style = small.copy(color = colors.ink, fontFamily = SerifText, fontWeight = FontWeight.SemiBold, fontSize = 12.sp),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        BlockSpec.Divider -> Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            Box(Modifier.width(36.dp).height(1.dp).background(colors.brass))
        }
        else -> Row(verticalAlignment = Alignment.CenterVertically) {
            when (spec) {
                is BlockSpec.Check -> Box(Modifier.size(9.dp).border(1.dp, colors.inkSoft.copy(alpha = 0.6f), CircleShape))
                is BlockSpec.Bullet -> Box(Modifier.size(4.dp).clip(CircleShape).background(colors.brass))
                else -> Unit
            }
            if (spec !is BlockSpec.Text) Spacer(Modifier.width(6.dp))
            if (text.isBlank()) {
                Box(Modifier.width(96.dp).height(1.dp).background(colors.inkSoft.copy(alpha = 0.3f)))
            } else {
                BasicText(text, style = small, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}
