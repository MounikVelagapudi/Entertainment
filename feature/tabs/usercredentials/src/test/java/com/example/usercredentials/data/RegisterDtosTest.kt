package com.example.usercredentials.data

import com.example.usercredentials.testdata.aRegisterRequestDto
import com.example.usercredentials.testdata.aRegisterUser
import org.junit.Assert.assertEquals
import org.junit.Test

class RegisterDtosTest {

    @Test
    fun `toDto copies every field`() {
        assertEquals(aRegisterRequestDto(), aRegisterUser().toDto())
    }

    @Test
    fun `toDomain copies every field`() {
        assertEquals(aRegisterUser(), aRegisterRequestDto().toDomain())
    }

    @Test
    fun `user survives a round trip`() {
        val user = aRegisterUser(name = "Sam", age = 41, salary = 9000, gender = "Female", career = "Chef")

        assertEquals(user, user.toDto().toDomain())
    }
}
