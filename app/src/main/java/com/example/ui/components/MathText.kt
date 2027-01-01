package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Native Jetpack Compose mathematical typesetting component.
 * Parses inline ($...$, \(...\)) and display ($$...$$, \[...\]) LaTeX expressions
 * and renders genuine visual fractions, radicals with overbars, superscripts/subscripts,
 * integrals/summations with limits, matrices, vector/bar accents, and Greek/math symbols.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MathText(
  text: String,
  modifier: Modifier = Modifier,
  color: Color = Color(0xFF0F172A),
  fontSize: TextUnit = 14.5.sp,
  lineHeight: TextUnit = 22.sp,
  fontWeight: FontWeight = FontWeight.Normal,
  equationBackground: Color = Color(0xFFF1F5F9),
  equationBorder: Color = Color(0xFFCBD5E1)
) {
  val segments = remember(text) { MathParser.splitIntoSegments(text) }

  // Fast path when there are no equations at all
  if (segments.size == 1 && segments[0] is MathSegment.PlainText) {
    Text(
      text = text,
      color = color,
      fontSize = fontSize,
      lineHeight = lineHeight,
      fontWeight = fontWeight,
      modifier = modifier
    )
    return
  }

  // Group consecutive inline segments into FlowRow paragraphs separated by display blocks
  val paragraphs = remember(segments) { MathParser.groupParagraphs(segments) }

  Column(
    modifier = modifier,
    verticalArrangement = Arrangement.spacedBy(6.dp)
  ) {
    paragraphs.forEach { para ->
      when (para) {
        is MathParagraph.DisplayBlock -> {
          val ast = remember(para.latex) { MathParser.parseLatex(para.latex) }
          Box(
            modifier = Modifier
              .fillMaxWidth()
              .background(equationBackground, RoundedCornerShape(8.dp))
              .border(1.dp, equationBorder, RoundedCornerShape(8.dp))
              .horizontalScroll(rememberScrollState())
              .padding(horizontal = 14.dp, vertical = 10.dp),
            contentAlignment = Alignment.Center
          ) {
            MathNodeRow(
              nodes = ast,
              color = color,
              fontSize = (fontSize.value * 1.12f).sp,
              isDisplay = true
            )
          }
        }

        is MathParagraph.InlineLine -> {
          FlowRow(
            horizontalArrangement = Arrangement.spacedBy(0.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp)
          ) {
            para.segments.forEach { seg ->
              when (seg) {
                is MathSegment.PlainText -> {
                  // Split plain text by words so inline equations wrap cleanly next to words
                  val tokens = MathParser.tokenizeWordsPreservingSpaces(seg.content)
                  tokens.forEach { tok ->
                    Text(
                      text = tok,
                      color = color,
                      fontSize = fontSize,
                      lineHeight = lineHeight,
                      fontWeight = fontWeight,
                      modifier = Modifier.align(Alignment.CenterVertically)
                    )
                  }
                }
                is MathSegment.InlineMath -> {
                  val ast = remember(seg.latex) { MathParser.parseLatex(seg.latex) }
                  Box(
                    modifier = Modifier
                      .align(Alignment.CenterVertically)
                      .padding(horizontal = 2.dp),
                    contentAlignment = Alignment.Center
                  ) {
                    MathNodeRow(
                      nodes = ast,
                      color = color,
                      fontSize = (fontSize.value * 1.03f).sp,
                      isDisplay = false
                    )
                  }
                }
                is MathSegment.DisplayMath -> Unit
              }
            }
          }
        }
      }
    }
  }
}

// ============================================================================
// AST & RENDERER
// ============================================================================

internal sealed interface MathSegment {
  data class PlainText(val content: String) : MathSegment
  data class InlineMath(val latex: String) : MathSegment
  data class DisplayMath(val latex: String) : MathSegment
}

internal sealed interface MathParagraph {
  data class InlineLine(val segments: List<MathSegment>) : MathParagraph
  data class DisplayBlock(val latex: String) : MathParagraph
}

sealed interface MathNode {
  data class Symbol(
    val text: String,
    val italic: Boolean = false,
    val bold: Boolean = false,
    val isOperator: Boolean = false,
    val scale: Float = 1f
  ) : MathNode

  data class Fraction(val numerator: List<MathNode>, val denominator: List<MathNode>) : MathNode
  data class Sqrt(val radicand: List<MathNode>, val degree: List<MathNode>? = null) : MathNode
  data class Script(
    val base: MathNode,
    val sup: List<MathNode>? = null,
    val sub: List<MathNode>? = null
  ) : MathNode

  data class BigOperator(
    val symbol: String,
    val lower: List<MathNode>? = null,
    val upper: List<MathNode>? = null
  ) : MathNode

  data class Accent(val base: List<MathNode>, val accentType: String) : MathNode
  data class Matrix(val rows: List<List<List<MathNode>>>, val delimiter: String) : MathNode
  data class Group(val children: List<MathNode>) : MathNode
}

@Composable
private fun MathNodeRow(
  nodes: List<MathNode>,
  color: Color,
  fontSize: TextUnit,
  isDisplay: Boolean
) {
  Row(
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(0.5.dp)
  ) {
    nodes.forEach { node ->
      MathNodeView(node = node, color = color, fontSize = fontSize, isDisplay = isDisplay)
    }
  }
}

@Composable
private fun MathNodeView(
  node: MathNode,
  color: Color,
  fontSize: TextUnit,
  isDisplay: Boolean
) {
  when (node) {
    is MathNode.Symbol -> {
      val pad = if (node.isOperator) 2.5.dp else 0.dp
      Text(
        text = node.text,
        color = color,
        fontSize = (fontSize.value * node.scale).sp,
        fontFamily = FontFamily.Serif,
        fontStyle = if (node.italic) FontStyle.Italic else FontStyle.Normal,
        fontWeight = if (node.bold) FontWeight.Bold else FontWeight.Medium,
        modifier = Modifier.padding(horizontal = pad)
      )
    }

    is MathNode.Group -> {
      MathNodeRow(nodes = node.children, color = color, fontSize = fontSize, isDisplay = isDisplay)
    }

    is MathNode.Fraction -> {
      val innerSize = (fontSize.value * (if (isDisplay) 0.86f else 0.78f)).coerceAtLeast(10f).sp
      Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
          .width(IntrinsicSize.Max)
          .padding(horizontal = 2.dp)
      ) {
        Box(
          modifier = Modifier.padding(horizontal = 3.dp, vertical = 1.dp),
          contentAlignment = Alignment.Center
        ) {
          MathNodeRow(nodes = node.numerator, color = color, fontSize = innerSize, isDisplay = false)
        }
        Box(
          modifier = Modifier
            .fillMaxWidth()
            .height(1.3.dp)
            .background(color)
        )
        Box(
          modifier = Modifier.padding(horizontal = 3.dp, vertical = 1.dp),
          contentAlignment = Alignment.Center
        ) {
          MathNodeRow(nodes = node.denominator, color = color, fontSize = innerSize, isDisplay = false)
        }
      }
    }

    is MathNode.Sqrt -> {
      val degSize = (fontSize.value * 0.56f).coerceAtLeast(8f).sp
      Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.padding(horizontal = 1.5.dp)
      ) {
        if (node.degree != null) {
          Box(modifier = Modifier.offset(x = 5.dp, y = (-5).dp)) {
            MathNodeRow(nodes = node.degree, color = color, fontSize = degSize, isDisplay = false)
          }
        }
        Row(
          verticalAlignment = Alignment.CenterVertically,
          modifier = Modifier.height(IntrinsicSize.Min)
        ) {
          // Drawn crisp radical hook
          Canvas(
            modifier = Modifier
              .width(10.dp)
              .fillMaxHeight()
              .padding(vertical = 1.dp)
          ) {
            val path = Path().apply {
              moveTo(0f, size.height * 0.62f)
              lineTo(size.width * 0.28f, size.height * 0.56f)
              lineTo(size.width * 0.52f, size.height * 0.96f)
              lineTo(size.width, 0f)
            }
            drawPath(
              path = path,
              color = color,
              style = Stroke(width = 1.5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
            )
          }
          // Radicand with top vinculum overbar
          Box(
            modifier = Modifier
              .drawBehind {
                drawLine(
                  color = color,
                  start = Offset(0f, 1.dp.toPx()),
                  end = Offset(size.width, 1.dp.toPx()),
                  strokeWidth = 1.5.dp.toPx()
                )
              }
              .padding(top = 3.dp, start = 2.dp, end = 3.dp, bottom = 1.dp)
          ) {
            MathNodeRow(nodes = node.radicand, color = color, fontSize = fontSize, isDisplay = isDisplay)
          }
        }
      }
    }

    is MathNode.Script -> {
      val scriptSize = (fontSize.value * 0.70f).coerceAtLeast(9f).sp
      Row(verticalAlignment = Alignment.CenterVertically) {
        MathNodeView(node = node.base, color = color, fontSize = fontSize, isDisplay = isDisplay)
        if (node.sup != null && node.sub != null) {
          Column(
            horizontalAlignment = Alignment.Start,
            modifier = Modifier.padding(start = 0.5.dp)
          ) {
            Box(modifier = Modifier.offset(y = (-2).dp)) {
              MathNodeRow(nodes = node.sup, color = color, fontSize = scriptSize, isDisplay = false)
            }
            Box(modifier = Modifier.offset(y = 1.dp)) {
              MathNodeRow(nodes = node.sub, color = color, fontSize = scriptSize, isDisplay = false)
            }
          }
        } else if (node.sup != null) {
          Box(modifier = Modifier.offset(y = (-fontSize.value * 0.34f).dp)) {
            MathNodeRow(nodes = node.sup, color = color, fontSize = scriptSize, isDisplay = false)
          }
        } else if (node.sub != null) {
          Box(modifier = Modifier.offset(y = (fontSize.value * 0.24f).dp)) {
            MathNodeRow(nodes = node.sub, color = color, fontSize = scriptSize, isDisplay = false)
          }
        }
      }
    }

    is MathNode.BigOperator -> {
      val limitSize = (fontSize.value * 0.66f).coerceAtLeast(8.5f).sp
      val opSize = if (node.symbol == "lim") (fontSize.value * 0.98f).sp else (fontSize.value * 1.45f).sp
      Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.padding(horizontal = 3.dp)
      ) {
        if (node.upper != null) {
          MathNodeRow(nodes = node.upper, color = color, fontSize = limitSize, isDisplay = false)
        }
        Text(
          text = node.symbol,
          color = color,
          fontSize = opSize,
          fontFamily = FontFamily.Serif,
          fontWeight = FontWeight.Normal,
          lineHeight = opSize
        )
        if (node.lower != null) {
          MathNodeRow(nodes = node.lower, color = color, fontSize = limitSize, isDisplay = false)
        }
      }
    }

    is MathNode.Accent -> {
      Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.padding(horizontal = 1.dp)
      ) {
        when (node.accentType) {
          "bar", "overline" -> Box(
            modifier = Modifier
              .width(IntrinsicSize.Max)
              .drawBehind {
                drawLine(
                  color = color,
                  start = Offset(0f, 1.dp.toPx()),
                  end = Offset(size.width, 1.dp.toPx()),
                  strokeWidth = 1.2.dp.toPx()
                )
              }
              .padding(top = 2.dp)
          ) {
            MathNodeRow(nodes = node.base, color = color, fontSize = fontSize, isDisplay = false)
          }
          "vec" -> {
            Text("→", color = color, fontSize = (fontSize.value * 0.62f).sp, lineHeight = 8.sp)
            MathNodeRow(nodes = node.base, color = color, fontSize = fontSize, isDisplay = false)
          }
          "hat" -> {
            Text("ˆ", color = color, fontSize = (fontSize.value * 0.72f).sp, lineHeight = 8.sp)
            MathNodeRow(nodes = node.base, color = color, fontSize = fontSize, isDisplay = false)
          }
          else -> {
            MathNodeRow(nodes = node.base, color = color, fontSize = fontSize, isDisplay = false)
          }
        }
      }
    }

    is MathNode.Matrix -> {
      val cellSize = (fontSize.value * 0.88f).sp
      Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
          .height(IntrinsicSize.Min)
          .padding(horizontal = 3.dp)
      ) {
        MatrixBracket(isLeft = true, delimiter = node.delimiter, color = color)
        Column(
          horizontalAlignment = Alignment.CenterHorizontally,
          verticalArrangement = Arrangement.spacedBy(4.dp),
          modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
        ) {
          node.rows.forEach { rowCells ->
            Row(
              horizontalArrangement = Arrangement.spacedBy(12.dp),
              verticalAlignment = Alignment.CenterVertically
            ) {
              rowCells.forEach { cell ->
                MathNodeRow(nodes = cell, color = color, fontSize = cellSize, isDisplay = false)
              }
            }
          }
        }
        MatrixBracket(isLeft = false, delimiter = node.delimiter, color = color)
      }
    }
  }
}

@Composable
private fun MatrixBracket(isLeft: Boolean, delimiter: String, color: Color) {
  Canvas(
    modifier = Modifier
      .width(7.dp)
      .fillMaxHeight()
  ) {
    val stroke = Stroke(width = 1.6.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
    val path = Path()
    when (delimiter) {
      "bmatrix" -> {
        if (isLeft) {
          path.moveTo(size.width, 0f)
          path.lineTo(1f, 0f)
          path.lineTo(1f, size.height)
          path.lineTo(size.width, size.height)
        } else {
          path.moveTo(0f, 0f)
          path.lineTo(size.width - 1f, 0f)
          path.lineTo(size.width - 1f, size.height)
          path.lineTo(0f, size.height)
        }
      }
      "vmatrix" -> {
        val x = size.width / 2f
        path.moveTo(x, 0f)
        path.lineTo(x, size.height)
      }
      else -> {
        // Curved parenthesis for pmatrix / default
        if (isLeft) {
          path.moveTo(size.width, 0f)
          path.quadraticTo(0f, size.height / 2f, size.width, size.height)
        } else {
          path.moveTo(0f, 0f)
          path.quadraticTo(size.width, size.height / 2f, 0f, size.height)
        }
      }
    }
    drawPath(path = path, color = color, style = stroke)
  }
}

// ============================================================================
// LATEX PARSER & UNICODE FORMATTER
// ============================================================================

object MathParser {
  private val SYMBOL_MAP = mapOf(
    "alpha" to "α", "beta" to "β", "gamma" to "γ", "delta" to "δ",
    "epsilon" to "ε", "varepsilon" to "ε", "zeta" to "ζ", "eta" to "η",
    "theta" to "θ", "vartheta" to "ϑ", "iota" to "ι", "kappa" to "κ",
    "lambda" to "λ", "mu" to "μ", "nu" to "ν", "xi" to "ξ",
    "pi" to "π", "rho" to "ρ", "sigma" to "σ", "tau" to "τ",
    "upsilon" to "υ", "phi" to "φ", "varphi" to "ϕ", "chi" to "χ",
    "psi" to "ψ", "omega" to "ω",
    "Gamma" to "Γ", "Delta" to "Δ", "Theta" to "Θ", "Lambda" to "Λ",
    "Xi" to "Ξ", "Pi" to "Π", "Sigma" to "Σ", "Phi" to "Φ",
    "Psi" to "Ψ", "Omega" to "Ω",
    "times" to "×", "div" to "÷", "cdot" to "·", "pm" to "±", "mp" to "∓",
    "leq" to "≤", "le" to "≤", "geq" to "≥", "ge" to "≥",
    "neq" to "≠", "ne" to "≠", "approx" to "≈", "equiv" to "≡",
    "propto" to "∝", "sim" to "∼", "infty" to "∞", "partial" to "∂",
    "nabla" to "∇", "degree" to "°", "circ" to "°", "angle" to "∠",
    "perp" to "⊥", "parallel" to "∥", "triangle" to "△",
    "to" to "→", "rightarrow" to "→", "leftarrow" to "←",
    "Rightarrow" to "⇒", "Leftarrow" to "⇐", "leftrightarrow" to "↔",
    "Leftrightarrow" to "⇔", "iff" to "⟺",
    "in" to "∈", "notin" to "∉", "subset" to "⊂", "subseteq" to "⊆",
    "supset" to "⊃", "supseteq" to "⊇", "cup" to "∪", "cap" to "∩",
    "emptyset" to "∅", "forall" to "∀", "exists" to "∃", "therefore" to "∴",
    "because" to "∵", "ldots" to "…", "cdots" to "⋯", "dots" to "…",
    "percent" to "%", "%" to "%", "quad" to "  ", "qquad" to "    ", "," to " ", ";" to " ", " " to " "
  )

  private val OPERATORS = setOf("+", "-", "=", "<", ">", "×", "÷", "±", "∓", "≤", "≥", "≠", "≈", "≡", "∝", "→", "⇒", "↔", "⇔", "∈", "∉", "⊂", "∪", "∩", "∴", "∵")
  private val FUNCTIONS = setOf("sin", "cos", "tan", "cot", "sec", "csc", "arcsin", "arccos", "arctan", "log", "ln", "exp", "det", "mod", "max", "min", "gcd", "lcm")

  internal fun tokenizeWordsPreservingSpaces(text: String): List<String> {
    val result = mutableListOf<String>()
    val regex = Regex("""\S+|\s+""")
    regex.findAll(text).forEach { result.add(it.value) }
    return result
  }

  internal fun splitIntoSegments(input: String): List<MathSegment> {
    if (!input.contains('$') && !input.contains("\\(") && !input.contains("\\[")) {
      return listOf(MathSegment.PlainText(input))
    }
    val out = mutableListOf<MathSegment>()
    val buf = StringBuilder()
    var i = 0
    val n = input.length

    fun flushPlain() {
      if (buf.isNotEmpty()) {
        out.add(MathSegment.PlainText(buf.toString()))
        buf.clear()
      }
    }

    while (i < n) {
      when {
        input.startsWith("$$", i) -> {
          val end = input.indexOf("$$", i + 2)
          if (end != -1) {
            flushPlain()
            out.add(MathSegment.DisplayMath(input.substring(i + 2, end).trim()))
            i = end + 2
          } else {
            buf.append(input[i]); i++
          }
        }
        input.startsWith("\\[", i) -> {
          val end = input.indexOf("\\]", i + 2)
          if (end != -1) {
            flushPlain()
            out.add(MathSegment.DisplayMath(input.substring(i + 2, end).trim()))
            i = end + 2
          } else {
            buf.append(input[i]); i++
          }
        }
        input.startsWith("\\(", i) -> {
          val end = input.indexOf("\\)", i + 2)
          if (end != -1) {
            flushPlain()
            out.add(MathSegment.InlineMath(input.substring(i + 2, end).trim()))
            i = end + 2
          } else {
            buf.append(input[i]); i++
          }
        }
        input[i] == '$' && (i == 0 || input[i - 1] != '\\') -> {
          val end = findClosingDollar(input, i + 1)
          if (end != -1 && end > i + 1) {
            flushPlain()
            out.add(MathSegment.InlineMath(input.substring(i + 1, end).trim()))
            i = end + 1
          } else {
            buf.append(input[i]); i++
          }
        }
        else -> {
          buf.append(input[i]); i++
        }
      }
    }
    flushPlain()
    return out
  }

  private fun findClosingDollar(s: String, start: Int): Int {
    var i = start
    while (i < s.length) {
      if (s[i] == '$' && s[i - 1] != '\\') return i
      i++
    }
    return -1
  }

  internal fun groupParagraphs(segments: List<MathSegment>): List<MathParagraph> {
    val result = mutableListOf<MathParagraph>()
    val currentLine = mutableListOf<MathSegment>()

    fun flushLine() {
      if (currentLine.isNotEmpty()) {
        result.add(MathParagraph.InlineLine(currentLine.toList()))
        currentLine.clear()
      }
    }

    segments.forEach { seg ->
      when (seg) {
        is MathSegment.DisplayMath -> {
          flushLine()
          result.add(MathParagraph.DisplayBlock(seg.latex))
        }
        is MathSegment.PlainText -> {
          val lines = seg.content.split("\n")
          lines.forEachIndexed { idx, line ->
            if (line.isNotEmpty()) currentLine.add(MathSegment.PlainText(line))
            if (idx < lines.lastIndex) flushLine()
          }
        }
        is MathSegment.InlineMath -> currentLine.add(seg)
      }
    }
    flushLine()
    return result
  }

  fun parseLatex(raw: String): List<MathNode> {
    val parser = LatexCursor(raw)
    return parser.parseSequence(stopChar = null)
  }

  /**
   * Produces a clean Unicode readable string for plain-text previews & PDF export.
   */
  fun toUnicodeReadable(input: String): String {
    var s = input
      .replace("$$", "")
      .replace("$", "")
      .replace("\\(", "")
      .replace("\\)", "")
      .replace("\\[", "")
      .replace("\\]", "")
      .replace(Regex("""\\dfrac\{([^}]*)\}\{([^}]*)\}"""), "($1)/($2)")
      .replace(Regex("""\\tfrac\{([^}]*)\}\{([^}]*)\}"""), "($1)/($2)")
      .replace(Regex("""\\frac\{([^}]*)\}\{([^}]*)\}"""), "($1)/($2)")
      .replace(Regex("""\\sqrt\{([^}]*)\}"""), "√($1)")
      .replace(Regex("""\\text\{([^}]*)\}"""), "$1")
      .replace(Regex("""\\mathrm\{([^}]*)\}"""), "$1")
      .replace(Regex("""\\mathbf\{([^}]*)\}"""), "$1")
      .replace("\\left", "")
      .replace("\\right", "")
    SYMBOL_MAP.forEach { (cmd, sym) ->
      if (cmd.all { it.isLetter() }) {
        s = s.replace(Regex("\\\\$cmd\\b"), sym)
      }
    }
    s = s.replace(Regex("""\^\{2\}|\^2"""), "²")
      .replace(Regex("""\^\{3\}|\^3"""), "³")
      .replace(Regex("""\^\{0\}|\^0"""), "⁰")
      .replace(Regex("""\^\{1\}|\^1"""), "¹")
      .replace(Regex("""_\{0\}|_0"""), "₀")
      .replace(Regex("""_\{1\}|_1"""), "₁")
      .replace(Regex("""_\{2\}|_2"""), "₂")
      .replace(Regex("""_\{3\}|_3"""), "₃")
      .replace(Regex("""_\{4\}|_4"""), "₄")
      .replace("\\int", "∫")
      .replace("\\sum", "∑")
      .replace("\\prod", "∏")
      .replace("\\lim", "lim")
    return s.replace("{", "").replace("}", "").trim()
  }

  private class LatexCursor(private val s: String) {
    private var i = 0

    private fun peek(): Char? = if (i < s.length) s[i] else null
    private fun next(): Char = s[i++]
    private fun skipSpaces() {
      while (i < s.length && s[i].isWhitespace()) i++
    }

    fun parseSequence(stopChar: Char?): List<MathNode> {
      val nodes = mutableListOf<MathNode>()
      while (i < s.length) {
        val c = s[i]
        if (stopChar != null && c == stopChar) {
          i++
          break
        }
        if (c == '\\' && s.startsWith("\\end{", i)) break
        if (c.isWhitespace()) {
          i++
          continue
        }
        val base = parseAtom() ?: continue
        // Attach any trailing superscripts/subscripts to the atom
        var sup: List<MathNode>? = null
        var sub: List<MathNode>? = null
        while (i < s.length) {
          skipSpaces()
          val p = peek()
          if (p == '^' && sup == null) {
            i++
            sup = parseArg()
          } else if (p == '_' && sub == null) {
            i++
            sub = parseArg()
          } else {
            break
          }
        }
        if (base is MathNode.BigOperator && (sup != null || sub != null)) {
          nodes.add(base.copy(upper = sup ?: base.upper, lower = sub ?: base.lower))
        } else if (sup != null || sub != null) {
          nodes.add(MathNode.Script(base = base, sup = sup, sub = sub))
        } else {
          nodes.add(base)
        }
      }
      return nodes
    }

    private fun parseArg(): List<MathNode> {
      skipSpaces()
      val c = peek() ?: return emptyList()
      return if (c == '{') {
        i++
        parseSequence(stopChar = '}')
      } else {
        val atom = parseAtom()
        if (atom != null) listOf(atom) else emptyList()
      }
    }

    private fun parseOptionalBracket(): List<MathNode>? {
      skipSpaces()
      return if (peek() == '[') {
        i++
        parseSequence(stopChar = ']')
      } else {
        null
      }
    }

    private fun readCommandName(): String {
      if (i >= s.length) return ""
      if (!s[i].isLetter()) return s[i++].toString()
      val start = i
      while (i < s.length && s[i].isLetter()) i++
      return s.substring(start, i)
    }

    private fun parseAtom(): MathNode? {
      skipSpaces()
      val c = peek() ?: return null
      return when {
        c == '{' -> {
          i++
          MathNode.Group(parseSequence(stopChar = '}'))
        }
        c == '\\' -> {
          i++
          val cmd = readCommandName()
          when (cmd) {
            "frac", "dfrac", "tfrac" -> {
              val num = parseArg()
              val den = parseArg()
              MathNode.Fraction(num, den)
            }
            "sqrt" -> {
              val deg = parseOptionalBracket()
              val rad = parseArg()
              MathNode.Sqrt(radicand = rad, degree = deg)
            }
            "int" -> MathNode.BigOperator("∫")
            "iint" -> MathNode.BigOperator("∬")
            "sum" -> MathNode.BigOperator("∑")
            "prod" -> MathNode.BigOperator("∏")
            "lim" -> MathNode.BigOperator("lim")
            "vec", "bar", "overline", "hat" -> MathNode.Accent(parseArg(), cmd)
            "text", "mathrm", "operatorname", "textrm" -> {
              val rawText = readRawBraced()
              MathNode.Symbol(rawText, italic = false)
            }
            "mathbf", "textbf" -> {
              val rawText = readRawBraced()
              MathNode.Symbol(rawText, italic = false, bold = true)
            }
            "left", "right" -> {
              skipSpaces()
              val d = peek()
              if (d != null) {
                if (d == '.') {
                  i++; null
                } else if (d == '\\') {
                  i++
                  val dCmd = readCommandName()
                  MathNode.Symbol(if (dCmd == "{" || dCmd == "}") dCmd else SYMBOL_MAP[dCmd] ?: dCmd, scale = 1.15f)
                } else {
                  i++
                  MathNode.Symbol(d.toString(), scale = 1.15f)
                }
              } else null
            }
            "begin" -> parseEnvironment()
            "end" -> {
              readRawBraced()
              null
            }
            in FUNCTIONS -> MathNode.Symbol(cmd, italic = false, isOperator = true)
            in SYMBOL_MAP -> {
              val sym = SYMBOL_MAP[cmd]!!
              MathNode.Symbol(sym, italic = false, isOperator = sym in OPERATORS)
            }
            else -> MathNode.Symbol(cmd, italic = false)
          }
        }
        c.isDigit() || c == '.' -> {
          val start = i
          while (i < s.length && (s[i].isDigit() || s[i] == '.')) i++
          MathNode.Symbol(s.substring(start, i), italic = false)
        }
        c.isLetter() -> {
          i++
          MathNode.Symbol(c.toString(), italic = true)
        }
        else -> {
          i++
          val mapped = if (c == '-') "−" else c.toString()
          MathNode.Symbol(mapped, italic = false, isOperator = c.toString() in OPERATORS || c == '-')
        }
      }
    }

    private fun readRawBraced(): String {
      skipSpaces()
      if (peek() != '{') return ""
      i++
      var depth = 1
      val start = i
      while (i < s.length && depth > 0) {
        when (s[i]) {
          '{' -> depth++
          '}' -> depth--
        }
        i++
      }
      return s.substring(start, (i - 1).coerceAtLeast(start))
    }

    private fun parseEnvironment(): MathNode? {
      val env = readRawBraced()
      val endMarker = "\\end{$env}"
      val endIdx = s.indexOf(endMarker, i)
      val body = if (endIdx != -1) {
        val b = s.substring(i, endIdx)
        i = endIdx + endMarker.length
        b
      } else {
        val b = s.substring(i)
        i = s.length
        b
      }
      val rows = body.split("\\\\")
        .map { it.trim() }
        .filter { it.isNotEmpty() }
        .map { rowStr ->
          rowStr.split("&").map { cellStr ->
            parseLatex(cellStr.trim())
          }
        }
      return MathNode.Matrix(rows = rows, delimiter = env)
    }
  }
}
