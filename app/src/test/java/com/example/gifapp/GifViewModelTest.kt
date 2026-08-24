package com.example.gifapp

import com.example.gifapp.network.GifData
import com.example.gifapp.network.GifImage
import com.example.gifapp.network.GifImages
import com.example.gifapp.network.GifRepository
import com.example.gifapp.network.GiphyPagination
import com.example.gifapp.network.GiphyResponse
import com.example.gifapp.ui.GifViewModel
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class GifViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    @Test
    fun emptyQuery_loadsTrendingOnStartup() = runTest {
        val repository = FakeGifRepository()
        val viewModel = GifViewModel(repository)

        advanceUntilIdle()

        assertEquals(1, repository.trendingCalls)
        assertEquals(2, viewModel.uiState.value.gifs.size)
        assertTrue(!viewModel.uiState.value.isSearch)
    }

    @Test
    fun typingWaitsForDebounceBeforeSearching() = runTest {
        val repository = FakeGifRepository()
        val viewModel = GifViewModel(repository)
        advanceUntilIdle()

        viewModel.onQueryChanged("cats")
        advanceTimeBy(449)
        assertEquals(0, repository.searchCalls)

        advanceTimeBy(1)
        advanceUntilIdle()

        assertEquals(1, repository.searchCalls)
        assertEquals("cats", repository.lastQuery)
        assertTrue(viewModel.uiState.value.isSearch)
    }

    @Test
    fun clearingQueryReturnsToTrending() = runTest {
        val repository = FakeGifRepository()
        val viewModel = GifViewModel(repository)
        advanceUntilIdle()

        viewModel.onQueryChanged("cats")
        advanceTimeBy(450)
        advanceUntilIdle()
        assertTrue(viewModel.uiState.value.isSearch)

        viewModel.onQueryChanged("")
        assertTrue(viewModel.uiState.value.gifs.isEmpty())

        advanceTimeBy(450)
        advanceUntilIdle()

        assertTrue(!viewModel.uiState.value.isSearch)
        assertEquals(2, viewModel.uiState.value.gifs.size)
        assertEquals(2, repository.trendingCalls)
    }

    @Test
    fun paginationAppendsResults() = runTest {
        val repository = FakeGifRepository()
        val viewModel = GifViewModel(repository)
        advanceUntilIdle()

        viewModel.loadNextPage()
        advanceUntilIdle()

        assertEquals(2, repository.trendingCalls)
        assertEquals(3, viewModel.uiState.value.gifs.size)
    }
}

private class FakeGifRepository : GifRepository {
    var trendingCalls = 0
    var searchCalls = 0
    var lastQuery = ""

    override suspend fun search(query: String, offset: Int, limit: Int): GiphyResponse {
        searchCalls++
        lastQuery = query
        return response(
            listOf(
                gif("search-1", "320", "240"),
                gif("search-2", "240", "320")
            )
        )
    }

    override suspend fun trending(offset: Int, limit: Int): GiphyResponse {
        trendingCalls++
        return if (offset == 0) {
            response(
                listOf(
                    gif("trend-1", "320", "240"),
                    gif("trend-2", "240", "320")
                )
            )
        } else {
            response(listOf(gif("trend-3", "320", "240")))
        }
    }

    private fun response(data: List<GifData>) = GiphyResponse(
        data = data,
        pagination = GiphyPagination(total_count = 3, count = data.size, offset = 0)
    )

    private fun gif(id: String, width: String, height: String) = GifData(
        id = id,
        title = id,
        images = GifImages(
            original = GifImage(
                url = "https://example.com/$id.gif",
                width = width,
                height = height
            )
        )
    )
}
