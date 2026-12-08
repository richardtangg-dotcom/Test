package se.passagerartv.car

import androidx.car.app.CarContext
import androidx.car.app.Screen
import androidx.car.app.model.Action
import androidx.car.app.model.ItemList
import androidx.car.app.model.Row
import androidx.car.app.model.SearchTemplate
import androidx.car.app.model.Template
import se.passagerartv.PlayerHub
import se.passagerartv.Site

/**
 * Sök med bilens tangentbord. Android Auto spärrar tangentbordet under körning –
 * då kan passageraren söka i mobilappen i stället.
 */
class SearchScreen(carContext: CarContext) : Screen(carContext) {
    private var query = ""

    override fun onGetTemplate(): Template {
        val list = ItemList.Builder()
        if (query.isBlank()) {
            list.setNoItemsMessage("Under körning: sök i Passagerar-TV i mobilen")
        } else {
            listOf(Site.YOUTUBE, Site.SVT).forEach { site ->
                list.addItem(
                    Row.Builder()
                        .setTitle("Sök på ${site.label}")
                        .addText(query)
                        .setOnClickListener { go(site) }
                        .build()
                )
            }
        }
        return SearchTemplate.Builder(object : SearchTemplate.SearchCallback {
            override fun onSearchTextChanged(searchText: String) {
                query = searchText
                invalidate()
            }

            override fun onSearchSubmitted(searchText: String) {
                query = searchText
                go(PlayerHub.state.site ?: Site.YOUTUBE)
            }
        })
            .setHeaderAction(Action.BACK)
            .setSearchHint("Sök video")
            .setInitialSearchText(query)
            .setShowKeyboardByDefault(true)
            .setItemList(list.build())
            .build()
    }

    private fun go(site: Site) {
        if (query.isBlank()) return
        PlayerHub.search(if (site == Site.BARN) Site.SVT else site, query)
        screenManager.pop()
    }
}
