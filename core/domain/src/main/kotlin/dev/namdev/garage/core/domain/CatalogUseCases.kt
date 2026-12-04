package dev.namdev.garage.core.domain

import dev.namdev.garage.core.model.Make
import java.time.Year
import javax.inject.Inject

class GetMakesUseCase @Inject constructor(private val catalog: CatalogRepository) {
    suspend operator fun invoke(query: String = ""): Result<List<Make>> = appResult {
        MakeSearch.filter(catalog.makes(), query)
    }
}

/** Search as you type: makes whose name contains the query, those starting with it first, then A to Z. */
object MakeSearch {
    fun filter(makes: List<Make>, query: String): List<Make> {
        val q = query.trim()
        return makes
            .filter { q.isEmpty() || it.name.contains(q, ignoreCase = true) }
            .sortedWith(compareBy<Make> { !it.name.startsWith(q, ignoreCase = true) }.thenBy { it.name })
    }
}

class GetModelsUseCase @Inject constructor(private val catalog: CatalogRepository) {
    suspend operator fun invoke(make: String, year: Int): Result<List<String>> = appResult {
        catalog.models(make, year).distinct().sortedWith(String.CASE_INSENSITIVE_ORDER)
    }
}

/** Model years the catalogue covers: from the 17-character VIN era to next year's models. */
object ModelYears {
    const val FIRST = 1981

    fun available(currentYear: Int = Year.now().value): List<Int> = (currentYear + 1 downTo FIRST).toList()
}
