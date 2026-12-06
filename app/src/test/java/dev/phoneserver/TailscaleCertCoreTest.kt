package dev.phoneserver

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import java.util.Calendar

class TailscaleCertCoreTest {
    @get:Rule val tmp = TemporaryFolder()

    @Test fun cacheFilesUseTailscaledSpelling() {
        val state = tmp.newFolder("state")
        assertEquals(File(state, "certs/phone-server-p.tail3d28bc.ts.net.crt"),
            TailscaleCertCore.cacheFile(state, "phone-server-p.tail3d28bc.ts.net", key = false))
        assertEquals(File(state, "certs/phone-server-p.tail3d28bc.ts.net.key"),
            TailscaleCertCore.cacheFile(state, "phone-server-p.tail3d28bc.ts.net.", key = true))
        assertEquals(File(state, "certs/wildcard_.example.ts.net.crt"),
            TailscaleCertCore.cacheFile(state, "*.example.ts.net", key = false))
    }

    @Test fun readsThePairTailscaledCaches() {
        val state = tmp.newFolder("state")
        write(state, CERT, KEY)
        val pair = TailscaleCertCore.read(state, DOMAIN)
        assertNotNull(pair)
        assertArrayEquals(CERT.toByteArray(), pair!!.first)
        assertArrayEquals(KEY.toByteArray(), pair.second)
    }

    @Test fun rejectsMissingMalformedExpiredAndMismatchedPairs() {
        val state = tmp.newFolder("state")
        assertNull("no files yet", TailscaleCertCore.read(state, DOMAIN))
        assertNull(TailscaleCertCore.pair("not a certificate".toByteArray(), KEY.toByteArray()))
        assertNull(TailscaleCertCore.pair(CERT.toByteArray(), "not a key".toByteArray()))
        val later = Calendar.getInstance().apply { add(Calendar.YEAR, 200) }.time
        assertNull("fixture expires in 2126", TailscaleCertCore.pair(CERT.toByteArray(), KEY.toByteArray(), later))
        assertNull("a different key must not pass",
            TailscaleCertCore.pair(CERT.toByteArray(), OTHER_KEY.toByteArray()))
        write(state, CERT, OTHER_KEY)
        assertNull(TailscaleCertCore.read(state, DOMAIN))
    }

    @Test fun installCopiesTheCachedPairToAdguardsPaths() {
        val state = tmp.newFolder("state")
        write(state, CERT, KEY)
        val target = tmp.newFolder("adguard")
        val certFile = File(target, "certs/fullchain.pem")
        val keyFile = File(target, "certs/privkey.pem")
        assertTrue(TailscaleCertCore.install(state, DOMAIN, certFile, keyFile))
        assertEquals(CERT.trim(), certFile.readText().trim())
        assertEquals(KEY.trim(), keyFile.readText().trim())
        assertTrue(certFile.isFile && keyFile.isFile)
    }

    private fun write(state: File, cert: String, key: String) {
        TailscaleCertCore.cacheFile(state, DOMAIN, key = false).apply {
            parentFile?.mkdirs()
            writeText(cert)
        }
        TailscaleCertCore.cacheFile(state, DOMAIN, key = true).writeText(key)
    }

    private companion object {
        const val DOMAIN = "phone-server-p.tail3d28bc.ts.net"

        val CERT = """
            -----BEGIN CERTIFICATE-----
            MIIDOTCCAiGgAwIBAgIUcYoUY6vGmak0e3u4HZ4k1c1xxiwwDQYJKoZIhvcNAQEL
            BQAwKzEpMCcGA1UEAwwgcGhvbmUtc2VydmVyLXAudGFpbDNkMjhiYy50cy5uZXQw
            IBcNMjYxMjA2MDgyMTUzWhgPMjEyNjExMTIwODIxNTNaMCsxKTAnBgNVBAMMIHBo
            b25lLXNlcnZlci1wLnRhaWwzZDI4YmMudHMubmV0MIIBIjANBgkqhkiG9w0BAQEF
            AAOCAQ8AMIIBCgKCAQEArwYt/GHZx3cf1OEleTYCnIfJciziWnec10K3RtHanM6M
            /v//++aQlmfrL+4zqKL1JxNw33+3VRiUqC5uFBQQBnNDDVYJKi0lipeFwRWsKk4Y
            oMNq8tABqobP15Sj42Bln4eaZMVAXIvoDg73kRbt73dkWy66jq3NeOHNJuEzg/AG
            TspKgar/D8mI5pQ0naMfH/v2oSF9aIM+RkUJ88+Xl2yEsZwZQB3Jbvr3COfAJF4k
            HY8wfSey4y/VWgyYjzlup8wAX9sjqASePiyQ2hk78HvCCK421ah49xbkhMPSvy1p
            FV7MGqnDwVl88phhiL+msEETFWkn+LRbKESOIf3G5QIDAQABo1MwUTAdBgNVHQ4E
            FgQUtg44XiLCQpdBiLQhmQisuynvdDMwHwYDVR0jBBgwFoAUtg44XiLCQpdBiLQh
            mQisuynvdDMwDwYDVR0TAQH/BAUwAwEB/zANBgkqhkiG9w0BAQsFAAOCAQEAMFUs
            rrTYXK7ufo8fWnwKZqK4Eg4E7tI1KzKiWTgGUr/uC9BQ5z/USVU3E5k6EoEyM2tD
            Tx185J5annO/KmFqM6Z6rxfaucMD+OTfBePBQRuAr/rhO26YC7Ld1c9GJPgQ6y8D
            A+Bmu1DmjNn0/UJZVQT39aME4WEwd5910OMsbdeLceB4JpLrJ9rSPXt21V9hkOBq
            LeDlhA31EMeH3vFB9kIDjqL3j+bKjO9yyRv6mR3bmTIrA7QM3BJX/8Rh/nDdJiRu
            /PozgDe10jYHyRMqo17ep2Z2OlrPNHLk58cmBqg+ONJd04zk+bq4uGzlreMUoXPT
            VRiS8cN5r3a01Us/Nw==
            -----END CERTIFICATE-----
        """.trimIndent()

        val KEY = """
            -----BEGIN PRIVATE KEY-----
            MIIEvgIBADANBgkqhkiG9w0BAQEFAASCBKgwggSkAgEAAoIBAQCvBi38YdnHdx/U
            4SV5NgKch8lyLOJad5zXQrdG0dqczoz+///75pCWZ+sv7jOoovUnE3Dff7dVGJSo
            Lm4UFBAGc0MNVgkqLSWKl4XBFawqThigw2ry0AGqhs/XlKPjYGWfh5pkxUBci+gO
            DveRFu3vd2RbLrqOrc144c0m4TOD8AZOykqBqv8PyYjmlDSdox8f+/ahIX1ogz5G
            RQnzz5eXbISxnBlAHclu+vcI58AkXiQdjzB9J7LjL9VaDJiPOW6nzABf2yOoBJ4+
            LJDaGTvwe8IIrjbVqHj3FuSEw9K/LWkVXswaqcPBWXzymGGIv6awQRMVaSf4tFso
            RI4h/cblAgMBAAECggEAIgZlBTXulOjTHtrgIpa93jlFj7UrEeRD8NMO9y0Pv0Em
            RuJ0nL9fZ2XvYkN/9m4rk3uji0d0WA4txB42lx+pV9+rbtnFcVYSgMVhIr64WAcT
            oZkr3uVSFZkcqa/DRo40Y1WEzcdM8lDefXEqbqHTAqUmtNU6PkeKdNAMxlysW58J
            AZwJIYhVPDbASJAmFdWZhdJsbokrQcHAxqRQQaTHJ8qTlCz1p2kno26D9c8HDwDt
            HytihS4HRoN8v1SVWSYYTAFy7l5z4FvtfWfIbpzSepV3GbygwBBiXOrRU4kHO9Oj
            fRbaEJ0fLV+z04mUvHarutPKaA9vbd5ybvhjybOsRwKBgQDX8gUKw8Dbno3nGO/g
            +sU5mw63fAAw9P7dydHKPwwfn7ldoIzD4VZKZLICuE8A0TRtNOHFNiPB7UD4zNQu
            xFYVG2vwHCXAwYM5Jd1iG2DOmyfq1jGiXajyWHjteDqdzwRV2lcrqm5K2pW4x2n/
            d6kWnfwrR9E67RHMt3OIsfssRwKBgQDPfQy59/mnvIDLKMRP+sL7/DjsYZGqRNHg
            YfxB/NFbcY/H4Q5VDSTE0qSsQN0gvK8Kr7j4DOyk02/8jdYsSsDrvGIss0eNBRyU
            TDcS4zmbEVpG304vPo72zhgZD1yspcHUMWiDlcDEHHJYAth1S5T3a/xdFMwwaZqx
            naiRapiFcwKBgCMK4CyWBZbeDPMChfLBXv3xHptB4RoQt8cv9/5U6te66K673fvv
            djxOSODOHevpBxPtr/F7zqOqp494VbpdHAcC0yo8txenj27XqSxBex0r6ndeWOGb
            R05EcyM+Dm0Lag2wh9LLLmixPfilS5ssROEptAEl/1sLm4bYAkSddUADAoGBAJX1
            pSsLZC6s+NDcZ/X+IMqKYoHFisfq8V0gtHbkyFM04lvt9rPVygtOyqGMR8WPWVt5
            4U+115rRDhEUWgStCn3WK4ZvFHmBhkRQSUWnYE0I35x1bEaNCjqqfZQvHCXTryEz
            jHv90dJrVODzPYqY09N3AnArxd//k0Rn1Bs1VYKtAoGBAKn1r7M/Z/ntud+HnVOr
            GhTTj/WXFM9jRl7nIMKrXrUhYWpfspz8n3ufBAD+0M01BmGh7ssE/owoHFi5iaP9
            pka2uqk3TlDUzoVaFIKbGCqh2NjQFcfILPkh38DewenvOZO57l3fXJz97uTlMzlI
            ZPriCOYRwSheGMCD5XdKN01t
            -----END PRIVATE KEY-----
        """.trimIndent()

        val OTHER_KEY = """
            -----BEGIN PRIVATE KEY-----
            MIIEvQIBADANBgkqhkiG9w0BAQEFAASCBKcwggSjAgEAAoIBAQDPVXlF5qTapjiO
            unW+sOZMo2zJIl2yUl72uibQHo+MclfX+RHgG0vkW969vODNk4XE1zCiWaoZRHZa
            BsGwzn5p2wuN2o0qdxZ4vK6leHS4g8zBcLuAEPPPhDbpT89ACjrEoZaai9x6gU5C
            SYeNXiUNtd8ZUwiXVrfhpbuAxk1BR08HvQpvZ6wc0B6/Ew9Vhq6MFbzflSMQ3P0W
            z2Rt6ZXvcW3meukv7XbyJH8+aaTO89oHzwANJm9FTmovZpvaujrroYOLO46IKDUu
            lW9T8tQxzC+SSrOyoDMIlvGZ9+VPPMOEb3ICtLqFHkMgXLqxTfM71EvgVCLP8wGu
            z9lf7+DrAgMBAAECggEAH1v9vkle6OVYS5o/Qeruwmu7ggaNJnIYA/hu826T5rnK
            uJNnFT77sRwGKiud0uo7wuSLahrmw/CbeA1qkWwCKc+kRT3nuSMPBo7/WW7JNLlW
            qHF9IqctwVbtmUdlgPmrHt+T8Gc0H2FcbWFCu+qf7x1xk5qAA6ftoxcWr6kOuU8i
            fs+7T9C7DsRrUft1sDTppVOPo9Blrs9zM0DDbuXNmWlgiV3PeGMIOWXR2RZLzIjT
            T+O6e/ASkeme8+2S3ZxzrAZvCMZjLPQJPmqDHFMrVObEAf73B1AeSDqAnbefJGL/
            bEeqaB+zVPCGMtMmj4VXsY9zqBnEW0tnM0Xb3cNITQKBgQD0qwiHQjsfn9OFvHS2
            Z91dGV4v4QmgnN3FOKouu0og2vRRUnm1F9rMFJfAbpWtAjHmNBxX/+Ho5HaDFJ6u
            UhElYLE4bQrab2h77yLSXWQ/z7gf/V4QBnKMHqkcCJa251XhU/AIsYgXfXZ2RXXt
            F+iTIKqI5OqeuSxMrjkS1nErnwKBgQDY78c4W33nZU4M8hHc0Ty/4wDEragzy3QE
            FNiAdbTKKH3WCoYo61ECLAVYqNpWRpAI6IaF6yMeaoyLyF6dZ2oMbT+7i8JMeVvC
            U7BMPD26NBRsvgBUvb/F3sPOdcdGZeJD/4eEFAdRxxtutdus0lT1HJEf4HOqq+Ay
            ia9Ek9+HNQKBgFj3xH8it0sVnB36XFpjxFvxOI2igBS2VfI8W63ojtkJpWPY4MbY
            KMijCFeCHs0tiiWSd2gMdQJx6SJbIiRzVSbJVUgWZqbtcgn2+CuUqDqH9wUy5bxg
            C9El6Qp3mQ5japgoJJWUsM8R4Ty6n1oaooi1jS2ASEx1O0Wa6MgP0FEzAoGAQw6L
            RE5zsq1L3RCOmPVMk/v1ZtZPIgOHzyMqcTrxMXQmwZzrL4bduZAl7uvy4axaJYbK
            3mZ6qpJA84xyQrGOxFyY0L44xy7UQFNiMY6FfiNPFPX+YDNvLhjX6d/aQ1aHBIHe
            P+N5B7xGLIimaNtzS3kTGwlkd6M9YCHTPZ2AAOkCgYEA33OFrc4f/qrKaIff3kKT
            d4TTz802a5EA8RZ0K+z6LZcmk7A30UiBKX5EiC88+Wpm0uJQ3/oU9LHRThPhvmYq
            LbBRPDjvdDIdLOkghUQLrA1I6fkEfWow2KE+HI9rrgBPu2UEwDv38DAzTeT5fydz
            XzSs77nwANBuCC28hjAF4cs=
            -----END PRIVATE KEY-----
        """.trimIndent()
    }
}

