package ru.alarmtrade.specmp.feature.mountpassport.presentation.model

import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext
import ru.alarmtrade.specmp.core.common.Response
import ru.alarmtrade.specmp.core.common.device.DeviceModel
import ru.alarmtrade.specmp.core.common.device.displayNameOf
import ru.alarmtrade.specmp.core.common.file.safeFileName
import ru.alarmtrade.specmp.core.common.getValueIfSuccess
import ru.alarmtrade.specmp.core.files.HtmlPdfRenderer
import ru.alarmtrade.specmp.core.files.PdfPageSetup
import ru.alarmtrade.specmp.core.files.PdfRenderResult
import ru.alarmtrade.specmp.feature.mountpassport.domain.model.MountPassport
import ru.alarmtrade.specmp.feature.mountpassport.domain.repository.PassportDocumentRepository
import ru.alarmtrade.specmp.feature.mountpassport.domain.repository.PassportReadingRepository
import ru.alarmtrade.specmp.feature.mountpassport.presentation.screen.editor.vehicleTitle

/**
 * PDF документа паспорта: HTML из SDK → PDF платформы с колонтитулом «Паспорт № …» и именем файла паспорта.
 * Модель в документе — полное имя по списку моделей (грузится один раз на сборщик; не загрузился — как в паспорте).
 */
internal class PassportPdfBuilder(
    private val documents: PassportDocumentRepository,
    private val reading: PassportReadingRepository,
    private val localizer: PassportDocumentLocalizer,
    private val renderer: HtmlPdfRenderer,
    private val io: CoroutineDispatcher,
) {
    private var unitModels: List<DeviceModel>? = null

    suspend fun build(passport: MountPassport): PassportPdfResult {
        val modelName = unitModelName(passport.unit.systemName, passport.unit.productName)
        val html = withContext(io) {
            documents.buildHtml(passport.id, localizer.strings(), localizer.format(), modelName)
        }
        if (html !is Response.Success) {
            return PassportPdfResult.Failed(PassportError.from((html as Response.Error).exception))
        }
        val fileName = safeFileName(localizer.fileName(passport.number, passport.fileSubject()))
        val setup = PdfPageSetup(footer = localizer.footer(passport.number))
        val rendered = renderer.render(html.value, fileName.removeSuffix(PDF_SUFFIX), setup)
        if (rendered !is PdfRenderResult.Rendered) return PassportPdfResult.Failed(PassportError.Unknown)
        return PassportPdfResult.Built(rendered.bytes, rendered.pageCount, fileName)
    }

    private suspend fun unitModelName(systemName: String, productName: String?): String? {
        val models = unitModels ?: withContext(io) { reading.unitModels() }.getValueIfSuccess().orEmpty()
            .also { unitModels = it }
        return models.displayNameOf(systemName, productName).takeIf { it != systemName }
    }
}

internal sealed interface PassportPdfResult {
    class Built(val bytes: ByteArray, val pageCount: Int, val fileName: String) : PassportPdfResult

    class Failed(val error: PassportError) : PassportPdfResult
}

/** Вторая часть имени файла: автомобиль (пробелы → `_`) или ID блока. */
internal fun MountPassport.fileSubject(): String = vehicleTitle()?.trim()?.replace(Whitespace, "_") ?: unit.systemId

private val Whitespace = Regex("\\s+")
private const val PDF_SUFFIX = ".pdf"
