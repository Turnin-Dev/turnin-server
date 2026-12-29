package com.turnin.common.db.schema

import com.turnin.common.db.BaseEntity
import com.turnin.common.db.BaseEntityClass
import com.turnin.common.db.BaseLongIdTable
import com.turnin.common.db.DatabaseUtils.timestamptz
import org.jetbrains.exposed.dao.id.EntityID
import org.jetbrains.exposed.sql.ReferenceOption

/** 생각 엔티티 클래스 (Exposed DSL 방식) */
object Thoughts : BaseLongIdTable("thought") {
    const val MAX_CONTENT_LENGTH = 150

    /** 생각이 달린 게시물. 게시물이 파기되면 생각은 보존하고 연결만 끊는다. (`null`) */
    val userKeywordId = optReference("user_keyword_id", UserKeywords, onDelete = ReferenceOption.SET_NULL)

    /** 생각을 남긴 게시물의 키워드. 게시물이 없어도 키워드를 표시하기 위해 저장한다. */
    val keywordId = reference("keyword_id", Keywords, onDelete = ReferenceOption.CASCADE)
    val authorId = reference("author_id", Users, onDelete = ReferenceOption.CASCADE)
    val content = varchar("content", MAX_CONTENT_LENGTH)

    /** 신고 누적으로 숨김 처리된 시각 */
    val hiddenAt = timestamptz("hidden_at", setDefault = false).nullable()

    init {
        // 동일 사용자는 동일 게시물에 생각을 1개만 작성할 수 있다.
        uniqueIndex("uq_thought_user_keyword_author", userKeywordId, authorId)

        // 게시물별 생각 목록 조회 (id 역순 = 최신순)
        index("idx_thought_user_keyword_id", false, userKeywordId, id)

        // 내가 남긴 생각 목록 조회 (id 역순 = 최신순), 계정 삭제 시 작성자의 생각 삭제
        index("idx_thought_author_id", false, authorId, id)

        // keywordId는 조회 조건으로 쓰지 않으므로 인덱스를 두지 않는다.
    }
}

/** 생각 엔티티 클래스 (Exposed DAO/ORM 방식) */
class ThoughtEntity(id: EntityID<Long>) : BaseEntity(id, Thoughts) {
    companion object : BaseEntityClass<ThoughtEntity>(Thoughts)

    var userKeywordId by Thoughts.userKeywordId
    var keywordId by Thoughts.keywordId
    var authorId by Thoughts.authorId
    var content by Thoughts.content
    var hiddenAt by Thoughts.hiddenAt
}
