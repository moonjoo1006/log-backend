package com.theo.log.domain.exception

class BusinessException(val errorCode: ErrorCode) : RuntimeException(errorCode.message)
