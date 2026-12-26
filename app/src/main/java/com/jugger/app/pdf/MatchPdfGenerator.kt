package com.jugger.app.pdf

import android.content.Context
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.os.Environment
import com.jugger.app.R
import com.jugger.app.data.model.IncidentType
import com.jugger.app.data.model.MatchEntity
import com.jugger.app.data.model.MatchFoulEntity
import com.jugger.app.data.model.MatchIncidentEntity
import com.jugger.app.data.model.MatchPlayerEntity
import com.jugger.app.data.model.PointEventEntity
import com.jugger.app.data.model.TeamSide
import com.jugger.app.domain.FoulRulesHelper
import com.jugger.app.domain.MatchStatsCalculator
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MatchPdfGenerator(private val context: Context) {

    fun generate(
        match: MatchEntity,
        players: List<MatchPlayerEntity>,
        events: List<PointEventEntity>,
        incidents: List<MatchIncidentEntity> = emptyList(),
        fouls: List<MatchFoulEntity> = emptyList()
    ): File {
        val stats = MatchStatsCalculator.calculate(events)
        val document = PdfDocument()

        val pageWidth = 595
        val pageHeight = 842
        val margin = 36f
        val contentWidth = pageWidth - margin * 2

        var pageNumber = 1
        var page = document.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create())
        var canvas = page.canvas
        var y = margin

        fun newPageIfNeeded(requiredHeight: Float) {
            if (y + requiredHeight > pageHeight - margin) {
                document.finishPage(page)
                pageNumber++
                page = document.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create())
                canvas = page.canvas
                y = margin
            }
        }

        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 20f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val subtitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(226, 232, 240)
            textSize = 11f
        }
        val sectionPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(5, 50, 135) // Azul Rey Jugger #053287
            textSize = 14f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(17, 24, 39) // Negro Texto UI #111827
            textSize = 10.5f
        }
        val boldBodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(3, 29, 82) // Azul Noche #031D52
            textSize = 10.5f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val mutedPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(90, 100, 117) // Gris Medio UI #5A6475
            textSize = 9.5f
        }
        val headerBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(3, 29, 82) // Azul Noche #031D52
        }
        val crimsonBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(161, 15, 42) // Rojo Carmesí #A10F2A
        }
        val goldBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(236, 200, 30) // Amarillo Oro #ECC81E
        }
        val azulReyBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(5, 50, 135) // Azul Rey #053287
        }
        val cardBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(238, 243, 250) // Azul Suave Fondo #EEF3FA
        }
        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(220, 226, 236) // Gris Borde UI #DCE2EC
            style = Paint.Style.STROKE
            strokeWidth = 1f
        }

        // 0. Tricolor Signature Top Bar (#ECC81E | #053287 | #A10F2A)
        val thirdW = contentWidth / 3f
        canvas.drawRect(margin, y, margin + thirdW, y + 5f, goldBgPaint)
        canvas.drawRect(margin + thirdW, y, margin + thirdW * 2f, y + 5f, azulReyBgPaint)
        canvas.drawRect(margin + thirdW * 2f, y, pageWidth - margin, y + 5f, crimsonBgPaint)
        y += 8f

        // 1. Header Banner (Línea Comité Arbitral / Jugger Colombia 2025)
        val dateStr = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault()).format(Date(match.createdAt))
        canvas.drawRoundRect(RectF(margin, y, pageWidth - margin, y + 72f), 8f, 8f, headerBgPaint)
        canvas.drawRect(margin, y + 66f, pageWidth - margin, y + 72f, crimsonBgPaint)
        canvas.drawText("ACTA OFICIAL DE PARTIDO — JUGGER COLOMBIA", margin + 16f, y + 28f, titlePaint)
        canvas.drawText("${match.title}   •   $dateStr", margin + 16f, y + 50f, subtitlePaint)

        // Official Logo in Header
        val logoBmp = BitmapFactory.decodeResource(context.resources, R.drawable.logo_jugger_colombia)
        if (logoBmp != null) {
            val logoBox = RectF(pageWidth - margin - 62f, y + 8f, pageWidth - margin - 10f, y + 60f)
            val whiteBg = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE }
            canvas.drawRoundRect(logoBox, 6f, 6f, whiteBg)
            canvas.drawBitmap(
                logoBmp,
                null,
                Rect(
                    (logoBox.left + 4f).toInt(),
                    (logoBox.top + 4f).toInt(),
                    (logoBox.right - 4f).toInt(),
                    (logoBox.bottom - 4f).toInt()
                ),
                null
            )
            logoBmp.recycle()
        }
        y += 86f

        // 2. Final Scoreboard Box
        canvas.drawRoundRect(RectF(margin, y, pageWidth - margin, y + 76f), 8f, 8f, cardBgPaint)
        canvas.drawRoundRect(RectF(margin, y, pageWidth - margin, y + 76f), 8f, 8f, borderPaint)

        val scoreBigPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(15, 23, 42)
            textSize = 28f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        val teamTitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(15, 23, 42)
            textSize = 13f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }

        val leftCenterX = margin + contentWidth * 0.25f
        val midX = margin + contentWidth * 0.50f
        val rightCenterX = margin + contentWidth * 0.75f

        canvas.drawText(match.teamAName, leftCenterX, y + 24f, teamTitlePaint)
        canvas.drawText("${match.teamAScore}", leftCenterX, y + 58f, scoreBigPaint)
        canvas.drawText("VS", midX, y + 48f, teamTitlePaint)
        canvas.drawText(match.teamBName, rightCenterX, y + 24f, teamTitlePaint)
        canvas.drawText("${match.teamBScore}", rightCenterX, y + 58f, scoreBigPaint)
        y += 94f

        // 3. Summary Statistics
        canvas.drawText("Resumen Estadístico", margin, y, sectionPaint)
        y += 10f

        val avgAStr = stats.teamAAvgStonesPerPoint?.let { String.format(Locale.US, "%.2f piedras/pto", it) } ?: "N/A"
        val avgBStr = stats.teamBAvgStonesPerPoint?.let { String.format(Locale.US, "%.2f piedras/pto", it) } ?: "N/A"
        val overallAvgStr = stats.overallAvgStonesPerPoint?.let { String.format(Locale.US, "%.2f piedras/pto", it) } ?: "N/A"
        val fastestStr = stats.fastestPointStones?.let { "$it piedras" } ?: "N/A"
        val longestStr = stats.longestPointStones?.let { "$it piedras" } ?: "N/A"

        canvas.drawRoundRect(RectF(margin, y, pageWidth - margin, y + 86f), 6f, 6f, cardBgPaint)
        canvas.drawRoundRect(RectF(margin, y, pageWidth - margin, y + 86f), 6f, 6f, borderPaint)

        val col1X = margin + 12f
        val col2X = margin + contentWidth * 0.52f
        canvas.drawText("Total piedras jugadas: ${match.totalStonesPlayed}", col1X, y + 22f, boldBodyPaint)
        canvas.drawText("Total puntos: ${stats.totalPoints}", col2X, y + 22f, boldBodyPaint)

        canvas.drawText("Promedio ${match.teamAName}: $avgAStr", col1X, y + 42f, bodyPaint)
        canvas.drawText("Promedio ${match.teamBName}: $avgBStr", col2X, y + 42f, bodyPaint)

        canvas.drawText("Promedio global: $overallAvgStr", col1X, y + 62f, bodyPaint)
        canvas.drawText("Punto más rápido / largo: $fastestStr / $longestStr", col2X, y + 62f, bodyPaint)
        y += 106f

        // 4. Rosters & Captain Signatures
        val teamAPlayers = players.filter { it.teamSide == TeamSide.A }
        val teamBPlayers = players.filter { it.teamSide == TeamSide.B }
        val maxPlayers = maxOf(teamAPlayers.size, teamBPlayers.size, 1)
        val rosterSectionHeight = 32f + maxPlayers * 15f + 95f
        newPageIfNeeded(rosterSectionHeight)

        canvas.drawText("Alineaciones y Validación de Capitanes", margin, y, sectionPaint)
        y += 16f

        val halfColWidth = (contentWidth - 16f) / 2f
        val teamBStartX = margin + halfColWidth + 16f

        canvas.drawText(match.teamAName, margin, y, boldBodyPaint)
        canvas.drawText(match.teamBName, teamBStartX, y, boldBodyPaint)
        y += 14f

        val listStartY = y
        teamAPlayers.forEachIndexed { idx, p ->
            val num = if (p.playerNumber.isNotBlank()) "#${p.playerNumber} " else ""
            canvas.drawText("• $num${p.playerName} (${p.playerRole})", margin + 4f, listStartY + idx * 14f, bodyPaint)
        }
        teamBPlayers.forEachIndexed { idx, p ->
            val num = if (p.playerNumber.isNotBlank()) "#${p.playerNumber} " else ""
            canvas.drawText("• $num${p.playerName} (${p.playerRole})", teamBStartX + 4f, listStartY + idx * 14f, bodyPaint)
        }

        y = listStartY + maxPlayers * 14f + 10f

        // Draw Captain Signatures
        drawSignatureBox(
            canvas = canvas,
            signaturePath = match.teamACaptainSignaturePath,
            validated = match.teamAValidated,
            label = "Firma Capitán — ${match.teamAName}",
            left = margin,
            top = y,
            width = halfColWidth,
            height = 68f,
            borderPaint = borderPaint,
            mutedPaint = mutedPaint
        )
        drawSignatureBox(
            canvas = canvas,
            signaturePath = match.teamBCaptainSignaturePath,
            validated = match.teamBValidated,
            label = "Firma Capitán — ${match.teamBName}",
            left = teamBStartX,
            top = y,
            width = halfColWidth,
            height = 68f,
            borderPaint = borderPaint,
            mutedPaint = mutedPaint
        )
        y += 90f

        // 5. Point-by-point Table
        newPageIfNeeded(60f)
        canvas.drawText("Detalle Cronológico de Puntos y Piedras", margin, y, sectionPaint)
        y += 14f

        val colX = floatArrayOf(
            margin,           // #
            margin + 32f,     // Mitad
            margin + 96f,     // Equipo
            margin + 266f,    // Marcador
            margin + 340f,    // Piedra #
            margin + 412f     // Piedras entre puntos
        )

        fun drawTableHeader() {
            canvas.drawRect(margin, y, pageWidth - margin, y + 22f, headerBgPaint)
            val thPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                textSize = 9.5f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            canvas.drawText("#", colX[0] + 6f, y + 15f, thPaint)
            canvas.drawText("Mitad", colX[1] + 4f, y + 15f, thPaint)
            canvas.drawText("Equipo", colX[2] + 4f, y + 15f, thPaint)
            canvas.drawText("Marcador", colX[3] + 4f, y + 15f, thPaint)
            canvas.drawText("Piedra", colX[4] + 4f, y + 15f, thPaint)
            canvas.drawText("Piedras jugadas", colX[5] + 4f, y + 15f, thPaint)
            y += 22f
        }

        drawTableHeader()

        if (events.isEmpty()) {
            canvas.drawText("No se registraron puntos en este partido.", margin + 8f, y + 18f, mutedPaint)
            y += 24f
        } else {
            events.forEachIndexed { index, ev ->
                if (y + 20f > pageHeight - margin) {
                    document.finishPage(page)
                    pageNumber++
                    page = document.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create())
                    canvas = page.canvas
                    y = margin
                    drawTableHeader()
                }
                if (index % 2 == 1) {
                    canvas.drawRect(margin, y, pageWidth - margin, y + 20f, cardBgPaint)
                }
                val halfStr = when (ev.half) {
                    1 -> "1.ª Mitad"
                    2 -> "2.ª Mitad"
                    else -> "Prórroga"
                }
                val teamName = if (ev.teamSide == TeamSide.A) match.teamAName else match.teamBName
                canvas.drawText("${index + 1}", colX[0] + 6f, y + 14f, bodyPaint)
                canvas.drawText(halfStr, colX[1] + 4f, y + 14f, bodyPaint)
                canvas.drawText(teamName.take(24), colX[2] + 4f, y + 14f, bodyPaint)
                canvas.drawText("${ev.teamAScoreAfter} - ${ev.teamBScoreAfter}", colX[3] + 4f, y + 14f, boldBodyPaint)
                canvas.drawText("${ev.stoneNumber}", colX[4] + 4f, y + 14f, bodyPaint)
                canvas.drawText("${ev.stonesSinceLastPoint} piedras", colX[5] + 4f, y + 14f, boldBodyPaint)
                y += 20f
            }
        }

        // 6. Referee Incidents (Annulled Points & 20-Stone Timeouts)
        y += 18f
        newPageIfNeeded(68f)
        canvas.drawText("Registro Arbitral: Anulaciones y Tiempos de Reorganización", margin, y, sectionPaint)
        y += 14f

        val incColX = floatArrayOf(
            margin,           // #
            margin + 28f,     // Mitad
            margin + 86f,     // Tipo
            margin + 178f     // Detalle
        )

        fun drawIncidentsHeader() {
            canvas.drawRect(margin, y, pageWidth - margin, y + 22f, headerBgPaint)
            val thPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                textSize = 9.5f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            canvas.drawText("#", incColX[0] + 6f, y + 15f, thPaint)
            canvas.drawText("Mitad", incColX[1] + 4f, y + 15f, thPaint)
            canvas.drawText("Tipo", incColX[2] + 4f, y + 15f, thPaint)
            canvas.drawText("Reporte", incColX[3] + 4f, y + 15f, thPaint)
            y += 22f
        }

        drawIncidentsHeader()

        if (incidents.isEmpty()) {
            canvas.drawText(
                "No se registraron anulaciones ni tiempos de reorganización.",
                margin + 8f,
                y + 18f,
                mutedPaint
            )
            y += 24f
        } else {
            incidents.forEachIndexed { index, inc ->
                if (y + 20f > pageHeight - margin) {
                    document.finishPage(page)
                    pageNumber++
                    page = document.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create())
                    canvas = page.canvas
                    y = margin
                    drawIncidentsHeader()
                }
                if (index % 2 == 1) {
                    canvas.drawRect(margin, y, pageWidth - margin, y + 20f, cardBgPaint)
                }
                val halfStr = when (inc.half) {
                    1 -> "1.ª Mitad"
                    2 -> "2.ª Mitad"
                    else -> "Prórroga"
                }
                val typeStr = when (inc.type) {
                    IncidentType.POINT_ANNULLED -> "Anulación"
                    IncidentType.PLAY_REPEATED -> "Repetición"
                    else -> "20 Piedras"
                }
                canvas.drawText("${index + 1}", incColX[0] + 6f, y + 14f, bodyPaint)
                canvas.drawText(halfStr, incColX[1] + 4f, y + 14f, bodyPaint)
                canvas.drawText(typeStr, incColX[2] + 4f, y + 14f, boldBodyPaint)
                canvas.drawText(inc.details.take(62), incColX[3] + 4f, y + 14f, bodyPaint)
                y += 20f
            }
        }

        // 7. Official Fouls & Disciplinary Sanctions (Manual Oficial de Arbitraje 2025 - Cap. 8)
        y += 18f
        newPageIfNeeded(72f)
        canvas.drawText("Formato Oficial de Faltas y Sanciones Disciplinarias", margin, y, sectionPaint)
        y += 14f

        if (fouls.isEmpty()) {
            canvas.drawText(
                "No se registraron llamados de atención ni faltas en este partido.",
                margin + 8f,
                y + 14f,
                mutedPaint
            )
            y += 22f
        } else {
            val teamAFoulsCount = fouls.count { it.teamSide == TeamSide.A }
            val teamBFoulsCount = fouls.count { it.teamSide == TeamSide.B }
            canvas.drawText(
                "Totales: ${match.teamAName} ($teamAFoulsCount)   •   ${match.teamBName} ($teamBFoulsCount)",
                margin,
                y + 10f,
                boldBodyPaint
            )
            y += 20f

            fouls.forEachIndexed { index, f ->
                val blockHeight = 76f
                newPageIfNeeded(blockHeight + 8f)

                canvas.drawRoundRect(RectF(margin, y, pageWidth - margin, y + blockHeight), 5f, 5f, cardBgPaint)
                canvas.drawRoundRect(RectF(margin, y, pageWidth - margin, y + blockHeight), 5f, 5f, borderPaint)

                val halfStr = when (f.half) {
                    1 -> "1.ª Mitad"
                    2 -> "2.ª Mitad"
                    else -> "Prórroga"
                }
                val phaseStr = if (f.gamePhase.isNotBlank()) " (${f.gamePhase})" else ""
                val teamName = if (f.teamSide == TeamSide.A) match.teamAName else match.teamBName
                val numStr = if (f.playerNumber.isNotBlank()) "#${f.playerNumber} " else ""
                val roleStr = if (f.playerRole.isNotBlank()) " - ${f.playerRole}" else ""
                val refStr = listOf(f.refereeRole, f.refereeName).filter { it.isNotBlank() }.joinToString(" / ")
                val evList = buildList {
                    if (f.hasVideo) add("Video")
                    if (f.hasPhoto) add("Foto")
                    if (f.witnesses.isNotBlank()) add("Testigos: ${f.witnesses}")
                }
                val evStr = if (evList.isEmpty()) "Ninguna" else evList.joinToString(", ")
                val commStr = if (f.sentToCommittee) "Sí (Comité)" else "No"

                canvas.drawText(
                    "#${index + 1}  ${FoulRulesHelper.severityLabel(f.severity).uppercase()}   |   $halfStr - Piedra ${f.stoneNumber}$phaseStr",
                    margin + 10f,
                    y + 15f,
                    boldBodyPaint
                )
                canvas.drawText(
                    "Jugador: $numStr${f.playerName}$roleStr ($teamName)   |   Reporta: $refStr".take(86),
                    margin + 10f,
                    y + 30f,
                    bodyPaint
                )
                canvas.drawText(
                    "Resumen: ${f.summary}".take(86),
                    margin + 10f,
                    y + 44f,
                    bodyPaint
                )
                canvas.drawText(
                    "Acción: ${f.actionTaken}".take(86),
                    margin + 10f,
                    y + 57f,
                    bodyPaint
                )
                canvas.drawText(
                    "Evidencias: $evStr   |   Comité: $commStr" +
                        if (f.observations.isNotBlank()) "   |   Obs: ${f.observations}" else "",
                    margin + 10f,
                    y + 70f,
                    mutedPaint
                )

                y += blockHeight + 8f
            }
        }

        // Official Footer Pills: LOVE · LIVE · JUGGER
        newPageIfNeeded(34f)
        val footerY = maxOf(y + 10f, pageHeight - margin - 24f)
        val pillGap = 8f
        val pillW = (contentWidth - pillGap * 2f) / 3f
        val pillTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 11f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        val pillDarkTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(17, 24, 39)
            textSize = 11f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        canvas.drawRoundRect(RectF(margin, footerY, margin + pillW, footerY + 22f), 6f, 6f, goldBgPaint)
        canvas.drawText("LOVE", margin + pillW / 2f, footerY + 15f, pillDarkTextPaint)

        val liveLeft = margin + pillW + pillGap
        canvas.drawRoundRect(RectF(liveLeft, footerY, liveLeft + pillW, footerY + 22f), 6f, 6f, azulReyBgPaint)
        canvas.drawText("LIVE", liveLeft + pillW / 2f, footerY + 15f, pillTextPaint)

        val juggerLeft = liveLeft + pillW + pillGap
        canvas.drawRoundRect(RectF(juggerLeft, footerY, juggerLeft + pillW, footerY + 22f), 6f, 6f, crimsonBgPaint)
        canvas.drawText("JUGGER", juggerLeft + pillW / 2f, footerY + 15f, pillTextPaint)

        document.finishPage(page)

        val reportsDir = File(
            context.getExternalFilesDir(Environment.DIRECTORY_DOCUMENTS),
            "JuggerReports"
        ).apply { mkdirs() }

        val safeTitle = match.title.replace(Regex("[^a-zA-Z0-9_-]"), "_").take(24)
        val fileName = "Jugger_${safeTitle}_${match.id}.pdf"
        val outFile = File(reportsDir, fileName)
        FileOutputStream(outFile).use { outputStream ->
            document.writeTo(outputStream)
        }
        document.close()
        return outFile
    }

    private fun drawSignatureBox(
        canvas: Canvas,
        signaturePath: String,
        validated: Boolean,
        label: String,
        left: Float,
        top: Float,
        width: Float,
        height: Float,
        borderPaint: Paint,
        mutedPaint: Paint
    ) {
        val boxRect = RectF(left, top, left + width, top + height)
        canvas.drawRoundRect(boxRect, 4f, 4f, borderPaint)

        val sigFile = if (signaturePath.isNotBlank()) File(signaturePath) else null
        if (sigFile != null && sigFile.exists()) {
            val bmp = BitmapFactory.decodeFile(sigFile.absolutePath)
            if (bmp != null) {
                val destRect = Rect(
                    (left + 8f).toInt(),
                    (top + 4f).toInt(),
                    (left + width - 8f).toInt(),
                    (top + height - 18f).toInt()
                )
                canvas.drawBitmap(bmp, null, destRect, null)
                bmp.recycle()
            }
        } else {
            val statusText = if (validated) "Validado" else "Sin firma"
            canvas.drawText(statusText, left + 12f, top + 30f, mutedPaint)
        }
        canvas.drawText(label, left + 8f, top + height - 5f, mutedPaint)
    }
}
