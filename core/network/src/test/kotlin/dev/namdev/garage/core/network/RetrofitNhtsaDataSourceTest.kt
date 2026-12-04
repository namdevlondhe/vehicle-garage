package dev.namdev.garage.core.network

import dev.namdev.garage.core.network.di.NetworkModule
import kotlinx.coroutines.test.runTest
import okhttp3.OkHttpClient
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Before
import org.junit.Test
import retrofit2.HttpException
import java.time.LocalDate

/** Real NHTSA responses (saved in src/test/resources) served by MockWebServer. */
class RetrofitNhtsaDataSourceTest {
    private val server = MockWebServer()
    private lateinit var source: RetrofitNhtsaDataSource

    @Before
    fun setUp() {
        server.start()
        val client = OkHttpClient()
        val url = server.url("/").toString()
        source = RetrofitNhtsaDataSource(
            NetworkModule.retrofit(url, client).create(VpicApi::class.java),
            NetworkModule.retrofit(url, client).create(RecallsApi::class.java),
        )
    }

    @After
    fun tearDown() = server.shutdown()

    private fun serve(fixture: String, code: Int = 200) {
        val body = javaClass.classLoader!!.getResource(fixture)?.readText() ?: fixture
        server.enqueue(MockResponse().setResponseCode(code).setBody(body))
    }

    @Test
    fun `decodes a VIN into a readable spec`() = runTest {
        serve("decode_accord.json")
        val spec = source.decodeVin("1HGCM82633A004352")

        assertEquals("/DecodeVinValues/1HGCM82633A004352?format=json", server.takeRequest().path)
        assertEquals("HONDA", spec.make)
        assertEquals("Accord", spec.model)
        assertEquals(2003, spec.year)
        assertEquals("EX-V6", spec.trim)
        assertEquals("3.0 L V6, 240 hp", spec.engine)
        assertEquals("5-speed automatic", spec.transmission)
        assertEquals("Marysville, Ohio, United States (USA)", spec.plant)
        assertNull(spec.driveType)
    }

    @Test
    fun `explains a VIN the decoder cannot read`() = runTest {
        serve("decode_unknown.json")
        try {
            source.decodeVin("ZZZZZZZZZZZZZZZZZ")
            fail("expected VinNotDecodedException")
        } catch (e: VinNotDecodedException) {
            assertTrue(e.reason, e.reason.startsWith("Check Digit (9th position) does not calculate properly; "))
            assertFalse(e.reason.contains("7 - "))
        }
    }

    @Test
    fun `maps recalls with their dates and parking advice`() = runTest {
        serve("recalls_accord.json")
        val recalls = source.recalls("HONDA", "Accord", 2003)

        assertEquals("/recalls/recallsByVehicle?make=HONDA&model=Accord&modelYear=2003", server.takeRequest().path)
        assertEquals(3, recalls.size)
        val first = recalls.first()
        assertEquals("19V182000", first.campaign)
        assertEquals(LocalDate.of(2019, 3, 6), first.reportedOn)
        assertEquals("AIR BAGS:FRONTAL:DRIVER SIDE:INFLATOR MODULE", first.component)
        assertFalse(first.parkIt)
    }

    @Test
    fun `no recalls is an answer, even though NHTSA sends it as HTTP 400`() = runTest {
        val empty = """{"Count":0,"Message":"Results returned successfully","results":[]}"""
        serve(empty)
        assertTrue(source.recalls("HONDA", "Nothing", 2003).isEmpty())
        serve(empty, code = 400)
        assertTrue(source.recalls("TOYOTA", "Corolla", 2022).isEmpty())
    }

    @Test(expected = HttpException::class)
    fun `a 400 that is not an empty result is still an error`() = runTest {
        serve("""{"error":"bad request"}""", code = 400)
        source.recalls("TOYOTA", "Corolla", 2022)
    }

    @Test
    fun `models come back without the duplicates vPIC sends`() = runTest {
        serve("models_honda_2003.json")
        val models = source.models("honda", 2003)
        assertEquals(models.distinct(), models)
        assertTrue("Accord" in models)
    }

    @Test
    fun `makes are mapped`() = runTest {
        serve("makes.json")
        assertEquals("ASTON MARTIN", source.carMakes().first().name)
    }

    @Test(expected = HttpException::class)
    fun `server errors surface as HttpException for the repository to translate`() = runTest {
        serve("{}", code = 503)
        source.recalls("HONDA", "Accord", 2003)
    }
}
