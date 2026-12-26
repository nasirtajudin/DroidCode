package com.droidc.data

/** Conversation enums shared by the chat UI and the future agent backend. */
enum class Role { USER, ASSISTANT }

enum class ChatPhase { IDLE, THINKING, RUNNING, AWAITING_APPROVAL, DONE }

enum class ApprovalState { PENDING, APPROVED, REJECTED }
