package com.example.usercredentials.testdata

import com.example.usercredentials.RegisterUiModel
import com.example.usercredentials.domain.RegisterUser

fun aRegisterUser(
    name: String = "Alex",
    age: Int = 30,
    salary: Int = 5000,
    gender: String = "Male",
    career: String = "Engineer"
) = RegisterUser(name, age, salary, gender, career)

/* A filled-in form whose fields match the given user. */
fun RegisterUiModel.filledWith(user: RegisterUser = aRegisterUser()) = copy(
    name = user.name,
    age = user.age,
    salary = user.salary,
    gender = user.gender,
    career = user.career
)
