package com.theo.log.application

import com.theo.log.domain.exception.BusinessException
import com.theo.log.domain.exception.ErrorCode
import org.springframework.beans.factory.annotation.Value
import org.springframework.stereotype.Service
import java.security.MessageDigest

@Service
class AdminAuthApplication(
    @Value("\${admin.key}") private val adminKey: String,
) {

    /** 입력한 키가 설정된 어드민 키와 같은지 확인한다. 키가 설정되지 않았으면 누구도 로그인할 수 없다. */
    fun verify(inputKey: String) {
        if (adminKey.isBlank() || !matches(inputKey)) {
            throw BusinessException(ErrorCode.INVALID_ADMIN_KEY)
        }
    }

    // 걸린 시간으로 키를 한 글자씩 추측하지 못하도록 길이와 무관하게 끝까지 비교한다.
    private fun matches(inputKey: String): Boolean =
        MessageDigest.isEqual(inputKey.toByteArray(), adminKey.toByteArray())
}
