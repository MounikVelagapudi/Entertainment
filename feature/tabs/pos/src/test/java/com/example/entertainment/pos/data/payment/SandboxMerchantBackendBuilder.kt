package com.example.entertainment.pos.data.payment

import com.example.entertainment.pos.domain.ProductCatalog

class SandboxMerchantBackendBuilder {
    fun build() = SandboxMerchantBackend(ProductCatalog())
}
