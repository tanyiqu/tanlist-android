package com.tanyiqu.tanlist.domain

private val USERNAME_REGEX = Regex("^[a-z0-9_]{3,32}$")

fun normalizeUsername(input: String): String = input.trim().lowercase()

fun validateUsername(input: String): String? {
    val normalized = normalizeUsername(input)
    return if (USERNAME_REGEX.matches(normalized)) null else "用户名需为 3–32 位小写字母、数字或下划线"
}

fun validatePassword(password: String): String? =
    if (password.length in 8..72) null else "密码长度需为 8–72 个字符"

fun validateDisplayName(input: String): String? {
    val trimmed = input.trim()
    return if (trimmed.length in 1..30) null else "显示名称需为 1–30 个字符"
}

fun validateListName(input: String): String? =
    if (input.trim().length in 1..30) null else "清单名称需为 1–30 个字符"

fun validateTagName(input: String): String? =
    if (input.trim().length in 1..20) null else "标签名称需为 1–20 个字符"

fun validateTaskTitle(input: String): String? =
    if (input.trim().length in 1..200) null else "标题不能为空且不超过 200 个字符"
