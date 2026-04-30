package com.professor.agent.service.curriculum;

public enum StudentIntent {
    DOUBT,              // student is confused about the current topic
    QUESTION,           // student asks a specific question about the subject
    ASSESSMENT_ANSWER,  // student is answering a quiz question
    READY_TO_PROCEED,   // student says they understand and want to continue
    OFF_TOPIC,          // student asks about something outside the subject
    GREETING,           // student greets or makes small talk
    KEYWORD_ONLY,       // student sent just a topic keyword with no context
    INTENT_SWITCH,      // student wants to change what they're doing mid-session
    DISTRESS,           // student expresses frustration or confusion
    BOOK_SEARCH,        // student is asking to find or search for books
    BOOK_SELECTION,     // student selects a book from the list
    AWAITING_BOOK_ACTION // student is deciding what to do with a book
}
