package com.theo.log.application

import com.theo.log.domain.exception.BusinessException
import com.theo.log.domain.exception.ErrorCode
import org.junit.jupiter.api.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class AdminAuthApplicationTest {

    @Test
    fun `설정된 키와 같으면 통과한다`() {
        AdminAuthApplication("secret").verify("secret")
    }

    @Test
    fun `설정된 키와 다르면 INVALID_ADMIN_KEY`() {
        val e = assertFailsWith<BusinessException> { AdminAuthApplication("secret").verify("wrong") }
        assertEquals(ErrorCode.INVALID_ADMIN_KEY, e.errorCode)
    }

    @Test
    fun `키가 설정되지 않았으면 빈 값을 넣어도 실패한다`() {
        val e = assertFailsWith<BusinessException> { AdminAuthApplication("").verify("") }
        assertEquals(ErrorCode.INVALID_ADMIN_KEY, e.errorCode)
    }
}
