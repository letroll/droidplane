package fr.julien.quievreux.droidplane2.data

import fr.julien.quievreux.droidplane2.core.log.Logger
import fr.julien.quievreux.droidplane2.data.model.MindMapUri
import fr.julien.quievreux.droidplane2.data.model.MindmapIndexes
import fr.julien.quievreux.droidplane2.data.model.Node
import fr.julien.quievreux.droidplane2.data.model.DeleteSnapshot
import fr.julien.quievreux.droidplane2.data.model.NodeAttribute
import fr.julien.quievreux.droidplane2.data.model.NodeAttribute.*
import fr.julien.quievreux.droidplane2.data.model.NodeRelation
import fr.julien.quievreux.droidplane2.data.model.NodeTag
import fr.julien.quievreux.droidplane2.data.model.NodeTag.*
import fr.julien.quievreux.droidplane2.data.model.NodeType.ArrowLink
import fr.julien.quievreux.droidplane2.data.model.NodeType.Font
import fr.julien.quievreux.droidplane2.data.search.SearchManager
import fr.julien.quievreux.droidplane2.data.util.HtmlTextExtractor
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.withContext
import org.xmlpull.v1.XmlPullParser
import org.xmlpull.v1.XmlPullParserFactory
import org.xmlpull.v1.XmlSerializer
import java.io.File
import java.io.FileOutputStream
import java.io.InputStream
import java.io.StringReader
import kotlin.math.abs
import kotlin.random.Random

class NodeManager(
    private val logger: Logger,
    private val nodeUtils: NodeUtils,
    private val xmlParseUtils: XmlParseUtils,
    val coroutineScope: CoroutineScope,
) : NodeManagerContract {

    private val _allNodes = MutableStateFlow(emptyList<Node>())
    override val allNodes: StateFlow<List<Node>> = _allNodes

    val allNodesId = _allNodes.map { nodes ->
        nodes.map { node ->
            node.numericId
        }
    }

    /**
     * A map that resolves node IDs to Node objects
     */
    private var mindmapIndexes: MindmapIndexes? = null

    override var rootNode: Node? = null
        private set

    private var currentMindMapUri: MindMapUri? = null
    private var currentMindMapDisplayName: String? = null
    private var mapVersion: String = DEFAULT_MAP_VERSION

    private val searchManager = SearchManager(
        scope = coroutineScope,
        logger = logger,
        nodesSource = _allNodes,
        fetchText = { node -> getNodeText(node) }
    )

    override fun getNodeByID(id: String?): Node? = mindmapIndexes?.nodesByIdIndex?.get(id)

    fun getNodeByNumericIndex(): Map<Int, Node>? = mindmapIndexes?.nodesByNumericIndex

    fun getNodeByIdIndex() = mindmapIndexes?.nodesByIdIndex

    inline fun <reified K, reified V> Map<K, V>?.orMutableMap(): MutableMap<K, V> = if (this == null) mutableMapOf() else toMutableMap()

    override fun getNodeByNumericId(nodeId: Int): Node? = getNodeByID(getNodeID(nodeId))

    override fun getNodeParent(childNodeId: Int): Node? = getNodeByNumericId(childNodeId)?.parentNode

    fun updatemMindmapIndexes(mindmapIndexes: MindmapIndexes) {
        this.mindmapIndexes = mindmapIndexes
    }

    fun updateNodeInMindMapIndexes(node: Node) {
        val nodesByIdIndex = getNodeByIdIndex().orMutableMap()
        val nodesByNumericIndex = getNodeByNumericIndex().orMutableMap()
        nodesByIdIndex[node.id] = node
        nodesByNumericIndex[node.numericId] = node

        updatemMindmapIndexes(
            MindmapIndexes(
                nodesByIdIndex = nodesByIdIndex,
                nodesByNumericIndex = nodesByNumericIndex
            )
        )
    }

    /**
     * Loads a mind map (*.mm) XML document into its internal DOM tree
     *
     * @param inputStream the inputStream to load
     */
    override suspend fun loadMindMapFromInputStream(
        inputStream: InputStream,
        onError: (Exception) -> Unit,
        onParentNodeUpdate: (Node) -> Unit,
        onLoadFinished: (() -> Unit)?,
    ) {
        logger.e("loadMindMapFromInputStream")
        val xpp: XmlPullParser?
        try {
            rootNode = null
            mapVersion = DEFAULT_MAP_VERSION
            _allNodes.value = emptyList()
            updatemMindmapIndexes(MindmapIndexes(emptyMap(), emptyMap()))
            // set up XML pull parsing
            val factory = XmlPullParserFactory.newInstance()
            factory.isNamespaceAware = true
            xpp = factory.newPullParser()
            val text = inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
            val sanitizedText = sanitizeXmlString(text)
            xpp.setInput(StringReader(sanitizedText))
            xpp.let {
                loadMindMapFromXml(
                    xpp = it,
                    onParentNodeUpdate = onParentNodeUpdate,
                    onReadFinish = onLoadFinished,
                    onError = onError,
                )
            }
        } catch (exeception: Exception) {
            onError(exeception)
        }
    }

    fun loadMindMapFromXml(
        xpp: XmlPullParser,
        onError: (Exception) -> Unit,
        onParentNodeUpdate: (Node) -> Unit,
        onReadFinish: (() -> Unit)? = null,
    ) {
        logger.e("loadMindMapFromXml")
        try {
            val nodes = mutableListOf<Node>()
            val allParsedNodes = mutableListOf<Node>() // Collect all parsed nodes in order
            var eventType = xpp.eventType
            var hasStartDocument = false
            while (eventType != XmlPullParser.END_DOCUMENT) {
                when (eventType) {
                    XmlPullParser.START_DOCUMENT -> {
                        hasStartDocument = true
                        logger.e("Received XML Start Document")
                    }

                    XmlPullParser.START_TAG -> {
                        loadXmlTagNode(xpp, nodes, allParsedNodes, onParentNodeUpdate)
                    }

                    XmlPullParser.END_TAG -> {
                        if (hasStartDocument.not()) {
                            onError(Exception("Received END_DOCUMENT without START_DOCUMENT"))
                        }
                        if (xpp.name == "node") {
                            nodes.removeAt(nodes.size - 1)
                        }
                    }

                    XmlPullParser.TEXT -> {
                        // do we have TEXT nodes in the viewModel at all?
                    }

                    else -> {
                        onError(IllegalStateException("Received unknown event $eventType"))
                    }
                }

                eventType = xpp.next()
            }

            // stack should now be empty
            if (nodes.isNotEmpty()) {
                onError(Exception("Stack should be empty"))
            }

            // After parsing, set the root node (first parsed node with no parent)
            if (allParsedNodes.isNotEmpty()) {
                rootNode = allParsedNodes.firstOrNull { it.parentNode == null } ?: allParsedNodes.first()
            }

            if (allParsedNodes.size > 1) {
                allParsedNodes.forEach { parsedNode ->
                    if (parsedNode.parentNode == null || parsedNode.childNodes.isEmpty()) {
                        parsedNode.isFolded = false
                    }
                }
            }

            // Ensure _allNodes contains all parsed nodes in the correct order
            _allNodes.value = allParsedNodes

            processMindMap()
            onReadFinish?.invoke()
        } catch (exception: Exception) {
            onError(exception)
        }
    }

    private fun loadXmlTagNode(
        xpp: XmlPullParser,
        nodes: MutableList<Node>,
        allParsedNodes: MutableList<Node>,
        onParentNodeUpdate: (Node) -> Unit,
    ) {
        with(xmlParseUtils) {
            when {
                xpp.name == MAP.text -> {
                    xpp.getAttributeValue(null, VERSION.text)
                        ?.takeIf { it.isNotBlank() }
                        ?.let { mapVersion = it }
                }

                xpp.name == NODE.text -> parseNodeText(
                    nodes = nodes,
                    xpp = xpp,
                    addChildIntoParent = { nodeRelation ->
                        addChildIntoParent(nodeRelation)
                        allParsedNodes.add(nodeRelation.child)
                    },
                    onParentNodeUpdate = { parsedNode ->
                        if (parsedNode.parentNode == null) {
                            allParsedNodes.add(parsedNode)
                        }
                        onParentNodeUpdate(parsedNode)
                    },
                )

                xpp.isRichContent() -> parseRichContent(xpp, nodes)

                xpp.name == Font.value || xpp.name == NodeTag.FONT.text -> parseFont(xpp, nodes)

                xpp.isIcon() || xpp.name == NodeTag.ICON.text -> parseIcon(xpp, nodes)

                xpp.name == ArrowLink.value || xpp.name == NodeTag.ARROWLINK.text -> parseArrowLink(xpp, nodes)

                xpp.name == NodeTag.ATTRIBUTE.text -> parseAttribute(xpp, nodes)

                xpp.name == NodeTag.CLOUD.text -> parseCloud(xpp, nodes)

                xpp.name == NodeTag.EDGE.text -> parseEdge(xpp, nodes)

                xpp.name == NodeTag.HOOK.text -> parseHook(xpp, nodes)

                else -> {
//                logger.w("Received unknown node " + xpp.name)
                }
            }
        }
    }

    private fun processMindMap() {
        // TODO: can we do this as we stream through the XML above?
        // load all nodes of root node into simplified Node, and index them by ID for faster lookup
        updatemMindmapIndexes(nodeUtils.loadAndIndexNodesByIds(rootNode))

        // Nodes can refer to other nodes with arrowlinks. We want to have the link on both ends of the link, so we can
        // now set the corresponding links
        nodeUtils.fillArrowLinks(getNodeByIdIndex())
    }

    fun addChildIntoParent(nodeRelation: NodeRelation) {
        nodeRelation.parent.addChildMindmapNode(nodeRelation.child)
    }

    fun updateRootNode(newNode: Node) {
        rootNode = newNode
        _allNodes.update {
            listOf(newNode)
        }
    }

    override fun createNewMindmap(rootTitle: String): Node {
        val time = System.currentTimeMillis()
        val numericId = 1
        val stringId = "ID_$numericId"
        val newRoot = Node(
            parentNode = null,
            id = stringId,
            numericId = numericId,
            text = rootTitle,
            creationDate = time,
            modificationDate = time,
            childNodes = mutableListOf(),
        )

        rootNode = newRoot
        mapVersion = DEFAULT_MAP_VERSION
        currentMindMapUri = null
        currentMindMapDisplayName = null
        _allNodes.value = listOf(newRoot)

        val newNodesById = mapOf(stringId to newRoot)
        val newNodesByNumeric = mapOf(numericId to newRoot)
        updatemMindmapIndexes(MindmapIndexes(newNodesById, newNodesByNumeric))

        return newRoot
    }

    override fun restoreRootNode(root: Node) {
        rootNode = root
        val allNodesList = mutableListOf<Node>()
        val newNodesById = mutableMapOf<String, Node>()
        val newNodesByNumeric = mutableMapOf<Int, Node>()
        val stack = ArrayDeque<Node>()
        stack.addLast(root)
        while (stack.isNotEmpty()) {
            val current = stack.removeLast()
            allNodesList.add(current)
            newNodesById[current.id] = current
            newNodesByNumeric[current.numericId] = current
            for (child in current.childNodes) {
                stack.addLast(child)
            }
        }
        _allNodes.value = allNodesList
        updatemMindmapIndexes(MindmapIndexes(newNodesById, newNodesByNumeric))
    }

    override fun getNodeText(node: Node): String? {
        getNodeByID(node.id)?.let { actualNode ->
            // if this is a cloned node, get the text from the original node
            if (actualNode.isClone()) {
                // TODO this now fails when loading, because the background indexing is not done yet - so we maybe should mark this as "pending", and put it into a queue, to be updated once the linked node is there
                val linkedNode = getNodeByID(actualNode.treeIdAttribute)
                if (linkedNode != null) {
                    return getNodeText(linkedNode)
                }
            }

            // if this is a rich text node, get the HTML content instead
            if (actualNode.text.isNullOrBlank()) {
                val richContent = actualNode.richText ?: actualNode.richTextContents.firstOrNull()
                if (richContent != null) {
                    return HtmlTextExtractor.extractPlainText(richContent)
                }
            }

            return actualNode.text
        } ?: run {
            if (node.text.isNullOrBlank()) {
                val richContent = node.richText ?: node.richTextContents.firstOrNull()
                if (richContent != null) {
                    return HtmlTextExtractor.extractPlainText(richContent)
                }
            }
            return node.text
        }
    }

    /**
     * Returns the full text content of a node for copying to clipboard.
     * Includes raw HTML for rich text nodes.
     */
    fun getNodeTextForCopy(node: Node): String? {
        getNodeByID(node.id)?.let { actualNode ->
            if (actualNode.isClone()) {
                val linkedNode = getNodeByID(actualNode.treeIdAttribute)
                if (linkedNode != null) {
                    return getNodeTextForCopy(linkedNode)
                }
            }

            // if this is a rich text node, return raw HTML
            if (actualNode.richTextContents.isNotEmpty()) {
                return actualNode.richTextContents.first()
            }

            return actualNode.text
        } ?: run {
            return node.text
        }
    }

    override fun search(
        query: String,
        onResultFound: () -> Unit,
    ) {
        searchManager.search(query, onResultFound)
    }

    fun getResultCount() = searchManager.getResultCount()

    override fun getSearchResult(): List<Node> = searchManager.getSearchResult().value

    fun getSearchResultFlow(): StateFlow<List<Node>> = searchManager.getSearchResult()

    override fun getSearchResultCount(): Int = searchManager.getSearchResult().value.size

    fun getMindmapDirectoryPath(debug: Boolean = false): String? {
        if (debug) logger.e("uri:$currentMindMapUri")
        val mindmapPath = currentMindMapUri?.path
        if (debug) logger.e("path $mindmapPath")
        val mindmapDirectoryPath = mindmapPath?.substring(0, mindmapPath.lastIndexOf("/"))
        if (debug) logger.e("directory path $mindmapDirectoryPath")
        return mindmapDirectoryPath
    }

    fun getMapUri(): MindMapUri? = currentMindMapUri

    fun getMindmapFileName(debug: Boolean = false): String? {
        if (debug) logger.e("uri:$currentMindMapUri, displayName:$currentMindMapDisplayName")
        currentMindMapDisplayName?.takeIf { it.isNotBlank() }?.let { return it }
        val mindmapPath = currentMindMapUri?.path
        if (debug) logger.e("path $mindmapPath")
        val mindmapFileName = mindmapPath?.substring(mindmapPath.lastIndexOf("/") + 1, mindmapPath.length)
        if (debug) logger.e("filename $mindmapFileName")
        return mindmapFileName
    }

    fun setMapUri(data: MindMapUri?, displayName: String? = null) {
        currentMindMapUri = data
        currentMindMapDisplayName = displayName?.takeIf { it.isNotBlank() }
        logger.e("setMapUri uri:$currentMindMapUri, displayName:$currentMindMapDisplayName")
    }

    override suspend fun serializeMindmap(
        filePath: String,
        filename: String,
        onError: (Exception) -> Unit,
        onSaveFinished: ((File) -> Unit)?,
    ) {
        if (isInvalidFilePath(filePath)) {
            onError.invoke(Exception("Invalid file path"))
            return
        }

        if (isInvalidFileName(filename)) {
            onError.invoke(Exception("Invalid file name"))
            return
        }

        val fileSaveDestination = File(filePath, filename)
        try {
            withContext(Dispatchers.IO) {
                logger.e("Saving mindmap to $fileSaveDestination")
                logger.e("Current nodes: ${_allNodes.first().size}")

                // First write to a temporary file
                val tempFile = File(filePath, "temp_$filename")
                logger.e("Writing to temp file: $tempFile")

                try {
                    FileOutputStream(tempFile).use { outputStream ->
                        val factory = XmlPullParserFactory.newInstance()
                        val serializer = factory.newSerializer()

                        serializer.setOutput(outputStream, "UTF-8")
                        serializer.startNodeTag(MAP)
                        serializer.nodeAttribute(VERSION, mapVersion)

                        // Get all nodes and create a map of parent ID to children
                        val nodes = _allNodes.first()
                        val childrenByParentId = nodes.groupBy { it.parentNode?.id }
                        logger.e("Children by parent: ${childrenByParentId.map { "${it.key}: ${it.value.size} children" }}")

                        // Find the root node (node with no parent)
                        val rootNodes = nodes.filter { it.parentNode == null }
                        logger.e("Found ${rootNodes.size} root nodes")

                        rootNodes.forEach { rootNode ->
                            logger.e("Serializing root node: ${rootNode.id}")
                            serializeNode(
                                serializer = serializer,
                                node = rootNode,
                                childrenByParentId = childrenByParentId,
                                onError = onError,
                            )
                        }

                        serializer.text(CHARIOT_RETURN)
                        serializer.endNodeTag(MAP)
                        serializer.endDocument()
                    }

                    // Atomically replace destination with temp file (fallback to copy + delete)
                    if (!tempFile.renameTo(fileSaveDestination)) {
                        tempFile.copyTo(fileSaveDestination, overwrite = true)
                        tempFile.delete()
                    }

                    logger.e("Save completed successfully")
                } catch (e: Exception) {
                    logger.e("Error during save: ${e.message}")
                    logger.e("Stack trace: ${e.stackTraceToString()}")
                    // Clean up temp file if it exists
                    if (tempFile.exists()) {
                        try {
                            tempFile.delete()
                        } catch (e: Exception) {
                            logger.e("Failed to delete temp file: ${e.message}")
                        }
                    }
                    throw e
                }
            }
            onSaveFinished?.invoke(fileSaveDestination)
        } catch (e: Exception) {
            logger.e("Save failed: ${e.message}")
            onError(e)
        }
    }

    fun isInvalidFilePath(filePath: String): Boolean = filePath.isBlank() || !filePath.contains("/") || !filePath.startsWith("/")

    fun isInvalidFileName(fileName: String): Boolean = fileName.isBlank() || !fileName.endsWith(".mm") || fileName == FILE_EXTENSION

    private fun getTabsForDepth(depth: Int) = TAB.repeat(depth)

    private fun serializeNode(
        serializer: XmlSerializer,
        node: Node,
        childrenByParentId: Map<String?, List<Node>>,
        depth: Int = 1,
        onError: (Exception) -> Unit,
    ) {
        try {
            serializer.text("$CHARIOT_RETURN${getTabsForDepth(depth)}")
            serializer.startNodeTag(NODE)

            // Write attributes in the correct order for Freeplane compatibility
            serializer.nodeAttribute(ID, node.id)
            node.creationDate?.let { date ->
                serializer.nodeAttribute(CREATED, date.toString())
            }
            node.modificationDate?.let { date ->
                serializer.nodeAttribute(MODIFIED, date.toString())
            }
            getNodeText(node)?.let { text ->
                serializer.nodeAttribute(TEXT, text)
            }
            node.position?.let {
                serializer.nodeAttribute(POSITION, it)
            }
            node.color?.let { serializer.nodeAttribute(COLOR, it) }
            node.backgroundColor?.let { serializer.nodeAttribute(BACKGROUND_COLOR, it) }
            node.style?.let { serializer.nodeAttribute(STYLE, it) }
            val hasChildren = node.childNodes.isNotEmpty() || !childrenByParentId[node.id].isNullOrEmpty()
            val isSingleRootMap = node.parentNode == null && !hasChildren
            if (node.isFolded && ((node.parentNode != null && hasChildren) || isSingleRootMap)) {
                serializer.nodeAttribute(FOLDED, "true")
            }
            node.hgap?.let { serializer.nodeAttribute(HGAP, it.toString()) }
            node.vgap?.let { serializer.nodeAttribute(VGAP, it.toString()) }
            node.vshift?.let { serializer.nodeAttribute(VSHIFT, it.toString()) }
            node.link?.let { link -> serializer.nodeAttribute(LINK, link.toString()) }

            // 1. Edge to parent
            node.edge?.let { edgeProps ->
                serializer.text("$CHARIOT_RETURN${getTabsForDepth(depth + 1)}")
                serializer.startNodeTag(NodeTag.EDGE)
                edgeProps.color?.let { c -> serializer.nodeAttribute(COLOR, c) }
                edgeProps.style?.let { s -> serializer.nodeAttribute(STYLE, s) }
                edgeProps.width?.let { w -> serializer.nodeAttribute(WIDTH, w) }
                serializer.endNodeTag(NodeTag.EDGE)
            }

            // 2. Font specification
            if (node.isItalic || node.isBold || node.fontName != null || node.fontSize != null) {
                serializer.text("$CHARIOT_RETURN${getTabsForDepth(depth + 1)}")
                serializer.startNodeTag(FONT)
                if (node.isItalic) serializer.nodeAttribute(ITALIC, "true")
                if (node.isBold) serializer.nodeAttribute(BOLD, "true")
                node.fontName?.let { fn -> serializer.nodeAttribute(NAME, fn) }
                node.fontSize?.let { fs -> serializer.nodeAttribute(SIZE, fs.toString()) }
                serializer.endNodeTag(FONT)
            }

            // 3. Cloud grouping
            node.cloud?.let { cloudProps ->
                serializer.text("$CHARIOT_RETURN${getTabsForDepth(depth + 1)}")
                serializer.startNodeTag(NodeTag.CLOUD)
                cloudProps.color?.let { c -> serializer.nodeAttribute(COLOR, c) }
                cloudProps.shape?.let { s -> serializer.nodeAttribute(SHAPE, s) }
                cloudProps.width?.let { w -> serializer.nodeAttribute(WIDTH, w.toString()) }
                serializer.endNodeTag(NodeTag.CLOUD)
            }

            // 4. Icons
            if (node.iconNames.isNotEmpty()) {
                node.iconNames.forEach { iconName ->
                    serializer.text("$CHARIOT_RETURN${getTabsForDepth(depth + 1)}")
                    serializer.startNodeTag(ICON)
                    serializer.nodeAttribute(BUILTIN, iconName)
                    serializer.endNodeTag(ICON)
                }
            }

            // 5. Freeplane Rich Content Elements (NODE, DETAILS, NOTE)
            node.richText?.let { richText ->
                serializeRichContent(serializer, "NODE", richText, depth + 1)
            } ?: run {
                if (node.richTextContents.isNotEmpty() && (node.richContentType == null || node.richContentType?.text == "NODE")) {
                    node.richTextContents.forEach { richTextContent ->
                        serializeRichContent(serializer, "NODE", richTextContent, depth + 1)
                    }
                }
            }

            node.detailsText?.let { details ->
                serializeRichContent(serializer, "DETAILS", details, depth + 1)
            }

            node.noteText?.let { note ->
                serializeRichContent(serializer, "NOTE", note, depth + 1)
            }

            // 6. Attributes table
            if (node.attributes.isNotEmpty()) {
                node.attributes.forEach { attributeEntry ->
                    serializer.text("$CHARIOT_RETURN${getTabsForDepth(depth + 1)}")
                    serializer.startNodeTag(NodeTag.ATTRIBUTE)
                    serializer.nodeAttribute(NAME, attributeEntry.name)
                    serializer.nodeAttribute(VALUE, attributeEntry.value)
                    attributeEntry.type?.let { t ->
                        serializer.nodeAttribute(TYPE, t)
                    }
                    serializer.endNodeTag(NodeTag.ATTRIBUTE)
                }
            }

            // 7. Arrow links / Connectors
            if (node.connectors.isNotEmpty()) {
                node.connectors.forEach { connector ->
                    serializer.text("$CHARIOT_RETURN${getTabsForDepth(depth + 1)}")
                    serializer.startNodeTag(ARROWLINK)
                    serializer.nodeAttribute(DESTINATION, connector.destinationId)
                    connector.color?.let { c -> serializer.nodeAttribute(COLOR, c) }
                    connector.startArrow?.let { sa -> serializer.nodeAttribute(STARTARROW, sa) }
                    connector.endArrow?.let { ea -> serializer.nodeAttribute(ENDARROW, ea) }
                    connector.startInclination?.let { si -> serializer.nodeAttribute(STARTINCLINATION, si) }
                    connector.endInclination?.let { ei -> serializer.nodeAttribute(ENDINCLINATION, ei) }
                    connector.sourceLabel?.let { sl -> serializer.nodeAttribute(SOURCE_LABEL, sl) }
                    connector.middleLabel?.let { ml -> serializer.nodeAttribute(MIDDLE_LABEL, ml) }
                    connector.targetLabel?.let { tl -> serializer.nodeAttribute(TARGET_LABEL, tl) }
                    if (connector.edgeLike) {
                        serializer.nodeAttribute(EDGE_LIKE, "true")
                    }
                    serializer.endNodeTag(ARROWLINK)
                }
            } else if (node.arrowLinkDestinationIds.isNotEmpty()) {
                node.arrowLinkDestinationIds.forEach { arrowLinkId ->
                    serializer.text("$CHARIOT_RETURN${getTabsForDepth(depth + 1)}")
                    serializer.startNodeTag(ARROWLINK)
                    serializer.nodeAttribute(DESTINATION, arrowLinkId)
                    serializer.endNodeTag(ARROWLINK)
                }
            }

            // 8. Hooks (External Objects, LaTeX, Generic Hooks)
            node.externalObject?.let { extObj ->
                serializer.text("$CHARIOT_RETURN${getTabsForDepth(depth + 1)}")
                serializer.startNodeTag(NodeTag.HOOK)
                serializer.nodeAttribute(NAME, "ExternalObject")
                serializer.nodeAttribute(URI, extObj.uri)
                extObj.size?.let { s -> serializer.nodeAttribute(SIZE, s.toString()) }
                serializer.endNodeTag(NodeTag.HOOK)
            }

            node.latexEquation?.let { eq ->
                serializer.text("$CHARIOT_RETURN${getTabsForDepth(depth + 1)}")
                serializer.startNodeTag(NodeTag.HOOK)
                serializer.nodeAttribute(NAME, "plugins/latex/LatexNodeHook.properties")
                serializer.nodeAttribute(EQUATION, eq)
                serializer.endNodeTag(NodeTag.HOOK)
            }

            if (node.genericHooks.isNotEmpty()) {
                node.genericHooks.forEach { hook ->
                    serializer.text("$CHARIOT_RETURN${getTabsForDepth(depth + 1)}")
                    serializer.startNodeTag(NodeTag.HOOK)
                    serializer.nodeAttribute(NAME, hook.name)
                    hook.attributes.forEach { (k, v) ->
                        if (!k.equals(NAME.text, ignoreCase = true)) {
                            serializer.attribute(null, k, sanitizeXmlString(v))
                        }
                    }
                    if (!hook.rawXml.isNullOrBlank()) {
                        writeRawXmlToSerializer(serializer, hook.rawXml)
                    } else {
                        hook.textContent?.let { text -> serializer.text(text) }
                    }
                    serializer.endNodeTag(NodeTag.HOOK)
                }
            }

            // Serialize child nodes recursively using the childrenByParentId map
            // Prefer node.childNodes ordering if available to maintain accurate sequence
            val childrenMapList = childrenByParentId[node.id] ?: emptyList()
            val children = if (node.childNodes.isNotEmpty()) {
                val nodeMap = childrenMapList.associateBy { it.id }
                node.childNodes.mapNotNull { child -> nodeMap[child.id] ?: child }
            } else {
                childrenMapList
            }
            children.forEach { childNode ->
                serializeNode(
                    serializer = serializer,
                    node = childNode,
                    childrenByParentId = childrenByParentId,
                    onError = onError,
                    depth = depth + 1,
                )
            }

            serializer.endNodeTag(NODE)
        } catch (exception: Exception) {
            onError(exception)
        }
    }

    private fun XmlSerializer.startNodeTag(nodeTag: NodeTag) {
        startTag(null, nodeTag.text)
    }

    private fun XmlSerializer.endNodeTag(nodeTag: NodeTag) {
        endTag(null, nodeTag.text)
    }

    private fun XmlSerializer.nodeAttribute(
        nodeAttribute: NodeAttribute,
        value: String,
    ) {
        attribute(null, nodeAttribute.text, sanitizeXmlString(value))
    }

    private fun serializeRichContent(
        serializer: XmlSerializer,
        type: String,
        content: String,
        depth: Int,
    ) {
        serializer.text("$CHARIOT_RETURN${getTabsForDepth(depth)}")
        serializer.startNodeTag(NodeTag.RICH_CONTENT)
        serializer.nodeAttribute(NodeAttribute.TYPE, type)
        val formattedContent = if (content.contains("<html", ignoreCase = true)) {
            content
        } else {
            "<html><head></head><body><p>$content</p></body></html>"
        }
        writeRawXmlToSerializer(serializer, formattedContent)
        serializer.text("$CHARIOT_RETURN${getTabsForDepth(depth)}")
        serializer.endNodeTag(NodeTag.RICH_CONTENT)
    }

    private fun writeRawXmlToSerializer(serializer: XmlSerializer, xmlString: String) {
        try {
            val factory = XmlPullParserFactory.newInstance()
            val parser = factory.newPullParser()
            val sanitizedXml = sanitizeXmlString(xmlString)
            parser.setInput(StringReader("<$RAW_XML_WRAPPER_TAG>$sanitizedXml</$RAW_XML_WRAPPER_TAG>"))
            var eventType = parser.eventType
            while (eventType != XmlPullParser.END_DOCUMENT) {
                when (eventType) {
                    XmlPullParser.START_TAG -> {
                        if (!(parser.depth == 1 && parser.name == RAW_XML_WRAPPER_TAG)) {
                            serializer.startTag(null, parser.name)
                            for (i in 0 until parser.attributeCount) {
                                serializer.attribute(null, parser.getAttributeName(i), parser.getAttributeValue(i))
                            }
                        }
                    }
                    XmlPullParser.END_TAG -> {
                        if (!(parser.depth == 1 && parser.name == RAW_XML_WRAPPER_TAG)) {
                            serializer.endTag(null, parser.name)
                        }
                    }
                    XmlPullParser.TEXT -> {
                        serializer.text(parser.text)
                    }
                    XmlPullParser.CDSECT -> {
                        serializer.cdsect(parser.text)
                    }
                }
                eventType = parser.next()
            }
        } catch (e: Exception) {
            serializer.text(xmlString)
        }
    }

    /**
     * addNode : try to add a node and return it's id on success
     */
    override suspend fun addNodeToMindmap(newValue: String, parentNode: Node?): Int? {
        if (newValue.isBlank()) {
            return null
        }
        val nodeNumericId = generateNodeNumericID()
        val time = System.currentTimeMillis()

        val newNode = Node(
            id = getNodeID(nodeNumericId),
            numericId = nodeNumericId,
            text = newValue,
            parentNode = parentNode,
            creationDate = time,
            modificationDate = time,
        )

        val updatedNodesMap = mutableMapOf<String, Node>()

        if (parentNode != null) {
            val currentParent = getNodeByID(parentNode.id) ?: parentNode
            val updatedParent = currentParent.copy(
                childNodes = ArrayList(currentParent.childNodes),
                richTextContents = ArrayList(currentParent.richTextContents),
                iconNames = ArrayList(currentParent.iconNames),
                arrowLinkDestinationIds = ArrayList(currentParent.arrowLinkDestinationIds),
                arrowLinkDestinationNodes = ArrayList(currentParent.arrowLinkDestinationNodes),
                arrowLinkIncomingNodes = ArrayList(currentParent.arrowLinkIncomingNodes),
                isFolded = false,
                modificationDate = time,
            )
            val fixedNewNode = newNode.copy(parentNode = updatedParent)
            updatedParent.childNodes.add(fixedNewNode)

            updatedNodesMap[fixedNewNode.id] = fixedNewNode
            updatedNodesMap[updatedParent.id] = updatedParent

            propagateUpdatedParentToRoot(updatedParent, updatedNodesMap)

            _allNodes.update { nodes ->
                val existingUpdated = nodes.map { node ->
                    updatedNodesMap[node.id] ?: node
                }
                if (existingUpdated.none { it.id == fixedNewNode.id }) {
                    existingUpdated + fixedNewNode
                } else {
                    existingUpdated
                }
            }
        } else {
            if (rootNode == null) {
                rootNode = newNode
            }
            _allNodes.update { it + newNode }
        }

        val allNodes = _allNodes.value
        val newNodesById = allNodes.associateBy { it.id }
        val newNodesByNumeric = allNodes.associateBy { it.numericId }
        updatemMindmapIndexes(MindmapIndexes(newNodesById, newNodesByNumeric))

        return nodeNumericId
    }

    /**
     * addNode (Node template) : creates a new node using [node] as a template, preserving all content fields
     * (detailsText, noteText, richText, latexEquation, attributes, iconNames, etc.).
     * The id and numericId from the template are discarded and replaced by newly generated values.
     * Returns the numeric ID of the newly created node, or null if creation failed.
     */
    override suspend fun addNodeToMindmap(node: Node, parentNode: Node?): Int? {
        val text = node.text.orEmpty()
        if (text.isBlank()) return null

        // First create the node with its text (handles tree wiring and index updates)
        val newNumericId = addNodeToMindmap(text, parentNode) ?: return null
        val newNodeId = getNodeID(newNumericId)

        // If the template carries extra fields, apply them via updateNode
        val hasExtraContent = node.detailsText != null
            || node.noteText != null
            || node.richText != null
            || node.latexEquation != null
            || node.attributes.isNotEmpty()
            || node.iconNames.isNotEmpty()
            || node.richTextContents.isNotEmpty()

        if (hasExtraContent) {
            val created = getNodeByID(newNodeId) ?: return newNumericId
            val enriched = created.copy(
                richText = node.richText,
                detailsText = node.detailsText,
                noteText = node.noteText,
                latexEquation = node.latexEquation,
                richContentType = node.richContentType,
                attributes = ArrayList(node.attributes),
                iconNames = ArrayList(node.iconNames),
                richTextContents = ArrayList(node.richTextContents),
            )
            updateNode(enriched)
        }

        return newNumericId
    }

    override suspend fun updateNodeText(nodeId: String, newText: String): Node? {
        val targetNode = getNodeByID(nodeId) ?: return null
        val time = System.currentTimeMillis()
        val updatedNode = targetNode.copy(
            text = newText,
            modificationDate = time,
        )

        var updatedParentNode: Node? = null
        _allNodes.update { nodes ->
            nodes.map { node ->
                when {
                    node.id == nodeId -> updatedNode

                    node.id == targetNode.parentNode?.id -> {
                        val childIndex = node.childNodes.indexOfFirst { it.id == nodeId }
                        if (childIndex != -1) {
                            val newChildren = ArrayList(node.childNodes)
                            newChildren[childIndex] = updatedNode
                            node.copy(childNodes = newChildren).also { updatedParentNode = it }
                        } else {
                            node
                        }
                    }

                    else -> node
                }
            }
        }

        updateNodeInMindMapIndexes(updatedNode)
        // Re-index the parent from the just-updated stream: the index still holds the
        // pre-edit parent copy, so re-reading it here would drop the new childNodes.
        updatedParentNode?.let { updatedParent ->
            updateNodeInMindMapIndexes(updatedParent)
            if (updatedParent.id == rootNode?.id) {
                rootNode = updatedParent
            }
        }

        if (targetNode.parentNode == null && updatedNode.id == rootNode?.id) {
            rootNode = updatedNode
        }

        return updatedNode
    }

    override suspend fun setNodeFolded(nodeId: String, isFolded: Boolean): Boolean {
        val targetNode = getNodeByID(nodeId) ?: return false
        if (targetNode.parentNode == null) return false
        if (isFolded && targetNode.childNodes.isEmpty()) return false

        val updatedNode = targetNode.copy(
            isFolded = isFolded,
            childNodes = targetNode.childNodes.toMutableList(),
        )
        val updatedNodesMap = mutableMapOf<String, Node>()
        updatedNodesMap[updatedNode.id] = updatedNode
        updateDescendantParents(updatedNode, updatedNodesMap)

        var currentChild = updatedNode
        var currentParent = currentChild.parentNode?.id?.let { getNodeByID(it) } ?: currentChild.parentNode
        while (currentParent != null) {
            val newChildren = currentParent.childNodes.toMutableList()
            val childIdx = newChildren.indexOfFirst { it.id == currentChild.id }
            val updatedAncestor = currentParent.copy(childNodes = mutableListOf())
            val fixedChild = currentChild.copy(
                parentNode = updatedAncestor,
                childNodes = currentChild.childNodes.toMutableList(),
            )
            updatedNodesMap[fixedChild.id] = fixedChild
            updateDescendantParents(fixedChild, updatedNodesMap)
            if (childIdx != -1) {
                newChildren[childIdx] = fixedChild
            }
            updatedAncestor.childNodes.addAll(newChildren)
            updatedAncestor.childNodes.replaceAll { c ->
                if (c.id == fixedChild.id) {
                    fixedChild
                } else {
                    val updatedC = c.copy(
                        parentNode = updatedAncestor,
                        childNodes = c.childNodes.toMutableList(),
                    )
                    updatedNodesMap[updatedC.id] = updatedC
                    updateDescendantParents(updatedC, updatedNodesMap)
                }
            }
            updatedNodesMap[updatedAncestor.id] = updatedAncestor
            if (updatedAncestor.id == rootNode?.id) {
                rootNode = updatedAncestor
                break
            }
            currentChild = updatedAncestor
            currentParent = currentChild.parentNode?.id?.let { updatedNodesMap[it] ?: getNodeByID(it) }
        }

        _allNodes.update { nodes ->
            nodes.map { node ->
                updatedNodesMap[node.id] ?: node
            }
        }
        updatemMindmapIndexes(nodeUtils.loadAndIndexNodesByIds(rootNode))
        return true
    }

    override suspend fun updateNode(updatedNode: Node): Boolean {
        val targetNode = getNodeByID(updatedNode.id) ?: return false
        val time = System.currentTimeMillis()
        val nodeWithTimestamp = updatedNode.copy(
            childNodes = updatedNode.childNodes.toMutableList(),
            modificationDate = time,
        )

        val updatedNodesMap = mutableMapOf<String, Node>()
        updatedNodesMap[nodeWithTimestamp.id] = nodeWithTimestamp
        updateDescendantParents(nodeWithTimestamp, updatedNodesMap)

        val parent = nodeWithTimestamp.parentNode ?: targetNode.parentNode
        if (parent != null) {
            val currentParent = getNodeByID(parent.id) ?: parent
            val childIdx = currentParent.childNodes.indexOfFirst { it.id == nodeWithTimestamp.id }
            val newChildren = currentParent.childNodes.toMutableList()
            if (childIdx != -1) {
                newChildren[childIdx] = nodeWithTimestamp
            } else {
                newChildren.add(nodeWithTimestamp)
            }
            val updatedParent = currentParent.copy(
                childNodes = newChildren,
                modificationDate = time,
            )
            updatedNodesMap[updatedParent.id] = updatedParent
            updateDescendantParents(updatedParent, updatedNodesMap)
            propagateUpdatedParentToRoot(updatedParent, updatedNodesMap)
        } else if (nodeWithTimestamp.id == rootNode?.id) {
            rootNode = nodeWithTimestamp
        }

        _allNodes.update { nodes ->
            nodes.map { node ->
                updatedNodesMap[node.id] ?: node
            }
        }

        updatemMindmapIndexes(nodeUtils.loadAndIndexNodesByIds(rootNode))

        return true
    }

    private fun updateDescendantParents(node: Node, updatedNodesMap: MutableMap<String, Node>): Node {
        node.childNodes.replaceAll { child ->
            val updatedChild = child.copy(
                parentNode = node,
                childNodes = child.childNodes.toMutableList(),
            )
            updatedNodesMap[updatedChild.id] = updatedChild
            updateDescendantParents(updatedChild, updatedNodesMap)
        }
        return node
    }

    private fun propagateUpdatedParentToRoot(
        updatedParent: Node,
        updatedNodesMap: MutableMap<String, Node>,
    ) {
        if (updatedParent.id == rootNode?.id) {
            updateDescendantParents(updatedParent, updatedNodesMap)
            rootNode = updatedParent
            return
        }

        var currentChild = updatedParent
        var currentParent = currentChild.parentNode?.id?.let { updatedNodesMap[it] ?: getNodeByID(it) }

        while (currentParent != null) {
            val newAncestorChildren = currentParent.childNodes.toMutableList()
            val childIdx = newAncestorChildren.indexOfFirst { it.id == currentChild.id }
            val updatedAncestor = currentParent.copy(
                childNodes = mutableListOf(),
                modificationDate = updatedParent.modificationDate ?: System.currentTimeMillis(),
            )

            val fixedChild = currentChild.copy(
                parentNode = updatedAncestor,
                childNodes = currentChild.childNodes.toMutableList(),
            )
            updatedNodesMap[fixedChild.id] = fixedChild
            updateDescendantParents(fixedChild, updatedNodesMap)

            if (childIdx != -1) {
                newAncestorChildren[childIdx] = fixedChild
            }
            updatedAncestor.childNodes.addAll(newAncestorChildren)
            updatedAncestor.childNodes.replaceAll { c ->
                if (c.id == fixedChild.id) {
                    fixedChild
                } else {
                    val updatedC = c.copy(
                        parentNode = updatedAncestor,
                        childNodes = c.childNodes.toMutableList(),
                    )
                    updatedNodesMap[updatedC.id] = updatedC
                    updateDescendantParents(updatedC, updatedNodesMap)
                }
            }
            updatedNodesMap[updatedAncestor.id] = updatedAncestor

            if (updatedAncestor.id == rootNode?.id) {
                rootNode = updatedAncestor
                break
            }
            currentChild = updatedAncestor
            currentParent = currentChild.parentNode?.id?.let { updatedNodesMap[it] ?: getNodeByID(it) }
        }
    }

    override suspend fun deleteNode(nodeId: String): Boolean {
        val targetNode = getNodeByID(nodeId) ?: return false

        // Prevent deletion of root node
        if (targetNode.parentNode == null) {
            logger.e("Attempted to delete root node, which is not allowed")
            return false
        }

        // Collect all node IDs to delete (target + all descendants)
        val idsToDelete = mutableSetOf<String>()
        fun collectDescendants(node: Node) {
            idsToDelete.add(node.id)
            for (child in node.childNodes) {
                collectDescendants(child)
            }
        }
        collectDescendants(targetNode)

        // Collect all numeric IDs to delete
        val numericIdsToDelete = idsToDelete.mapNotNull { id ->
            getNodeByID(id)?.numericId
        }.toSet()

        val parentRef = targetNode.parentNode ?: return false
        val directParent = getNodeByID(parentRef.id) ?: parentRef
        val updatedNodesMap = mutableMapOf<String, Node>()

        // Filter out deleted nodes from parent's children
        val survivingChildren = directParent.childNodes.filter { it.id !in idsToDelete }
        val updatedParent = directParent.copy(
            childNodes = mutableListOf(),
            isFolded = if (survivingChildren.isEmpty()) false else directParent.isFolded,
        )
        val updatedChildren = survivingChildren.map { child ->
            val updatedChild = child.copy(parentNode = updatedParent)
            updatedNodesMap[updatedChild.id] = updatedChild
            updateDescendantParents(updatedChild, updatedNodesMap)
            updatedChild
        }.toMutableList()
        updatedParent.childNodes.addAll(updatedChildren)
        updatedNodesMap[updatedParent.id] = updatedParent

        // Propagate updated parent upward through ancestor nodes to rootNode
        propagateUpdatedParentToRoot(updatedParent, updatedNodesMap)

        // Update the nodes list: remove all deleted nodes, update modified nodes
        _allNodes.update { nodes ->
            nodes.filter { it.id !in idsToDelete }.map { node ->
                updatedNodesMap[node.id] ?: node
            }
        }

        // Rebuild indexes from the updated _allNodes to ensure consistency
        val allNodes = _allNodes.value
        val newNodesById = allNodes.associateBy { it.id }
        val newNodesByNumeric = allNodes.associateBy { it.numericId }
        updatemMindmapIndexes(MindmapIndexes(newNodesById, newNodesByNumeric))

        // Clean up external links for deleted nodes
        for (deletedId in idsToDelete) {
            val deletedNode = getNodeByID(deletedId)
            if (deletedNode?.link != null) {
                // Link is cleaned up with node removal
            }
        }

        val remainingNodes = _allNodes.value
        val modifiedNodesMap = mutableMapOf<String, Node>()
        for (node in remainingNodes) {
            try {
                // Remove deleted node references from connectors and arrow link lists
                val updatedConnectors = node.connectors.filter { it.destinationId !in idsToDelete }.toMutableList()
                val updatedDestIds = node.arrowLinkDestinationIds.filter { it !in idsToDelete }.toMutableList()
                val updatedDestNodes = node.arrowLinkDestinationNodes.filter { it.id !in idsToDelete }.toMutableList()
                val updatedIncomingNodes = node.arrowLinkIncomingNodes.filter { it.id !in idsToDelete }.toMutableList()
                if (updatedConnectors.size != node.connectors.size ||
                    updatedDestIds != node.arrowLinkDestinationIds ||
                    updatedDestNodes != node.arrowLinkDestinationNodes ||
                    updatedIncomingNodes != node.arrowLinkIncomingNodes) {
                    val updatedNode = node.copy(
                        connectors = updatedConnectors,
                        arrowLinkDestinationIds = updatedDestIds,
                        arrowLinkDestinationNodes = updatedDestNodes,
                        arrowLinkIncomingNodes = updatedIncomingNodes
                    )
                    modifiedNodesMap[updatedNode.id] = updatedNode
                    updateNodeInMindMapIndexes(updatedNode)
                }
            } catch (e: Exception) {
                logger.e("deleteNode: error cleaning arrow links for node ${node.id}: ${e.message}")
            }
        }

        if (modifiedNodesMap.isNotEmpty()) {
            _allNodes.update { nodes ->
                nodes.map { modifiedNodesMap[it.id] ?: it }
            }
            rootNode?.let { root ->
                fun updateTree(n: Node): Node {
                    val mod = modifiedNodesMap[n.id] ?: n
                    val newChildren = mod.childNodes.map { updateTree(it) }.toMutableList()
                    return mod.copy(childNodes = newChildren)
                }
                rootNode = updateTree(root)
            }
            updatemMindmapIndexes(nodeUtils.loadAndIndexNodesByIds(rootNode))
            nodeUtils.fillArrowLinks(getNodeByIdIndex())
        }

        return true
    }

    override suspend fun createDeleteSnapshot(nodeId: String): DeleteSnapshot? {
        val targetNode = getNodeByID(nodeId) ?: return null
        
        // Prevent deletion of root node (handled at ViewModel level, but also enforce here)
        if (targetNode.parentNode == null) {
            logger.e("Attempted to create snapshot of root node, which is not allowed")
            return null
        }
        
        val parentNode = targetNode.parentNode!!
        val parentChildIndex = parentNode.childNodes.indexOfFirst { it.id == nodeId }
        if (parentChildIndex == -1) {
            logger.e("Node $nodeId not found in parent's children")
            return null
        }
        
        return DeleteSnapshot.create(targetNode, parentNode, parentChildIndex)
    }

    override suspend fun restoreSubtree(snapshot: DeleteSnapshot): Boolean {
        // Verify parent still exists
        val parentNode = getNodeByID(snapshot.parentNodeId) ?: return false
        
        // Verify the index is still valid
        if (snapshot.parentChildIndex < 0 || snapshot.parentChildIndex > parentNode.childNodes.size) {
            logger.e("Invalid parentChildIndex in snapshot: ${snapshot.parentChildIndex}")
            return false
        }
        
        // Rebuild the subtree with new node instances but preserving IDs and timestamps
        val restoredNodes = mutableMapOf<String, Node>()
        
        // First, rebuild all nodes in the subtree
        for (originalNode in snapshot.deletedSubtree) {
            // Create a copy with all original properties preserved
            val restoredNode = originalNode.copy()
            restoredNodes[originalNode.id] = restoredNode
        }
        
        // Rebuild parent-child relationships
        for (originalNode in snapshot.deletedSubtree) {
            val restoredNode = restoredNodes[originalNode.id] ?: continue
            for (child in originalNode.childNodes) {
                val restoredChild = restoredNodes[child.id]
                if (restoredChild != null) {
                    // Update the child's parent reference
                    val updatedChild = restoredChild.copy(parentNode = restoredNode)
                    restoredNodes[child.id] = updatedChild
                }
            }
        }
        
        // Insert the restored subtree back into the parent's children at the original index
        val restoredRoot = restoredNodes[snapshot.deletedNodeId] ?: return false
        val newChildren = parentNode.childNodes.toMutableList()
        newChildren.add(snapshot.parentChildIndex, restoredRoot)

        val updatedParent = parentNode.copy(childNodes = mutableListOf(), isFolded = false)
        val updatedRestoredRoot = restoredRoot.copy(parentNode = updatedParent)
        restoredNodes[snapshot.deletedNodeId] = updatedRestoredRoot

        val updatedParentChildren = newChildren.map { child ->
            if (child.id == snapshot.deletedNodeId) {
                updatedRestoredRoot
            } else {
                child.copy(parentNode = updatedParent)
            }
        }.toMutableList()
        updatedParent.childNodes.addAll(updatedParentChildren)

        val updatedNodesMap = mutableMapOf<String, Node>()
        updatedNodesMap[updatedParent.id] = updatedParent
        for (child in updatedParentChildren) {
            updatedNodesMap[child.id] = child
            updateDescendantParents(child, updatedNodesMap)
        }
        for ((k, v) in restoredNodes) {
            if (k != snapshot.deletedNodeId) {
                updatedNodesMap[k] = v
            }
        }

        propagateUpdatedParentToRoot(updatedParent, updatedNodesMap)

        // Update all nodes in the hierarchy
        _allNodes.update { nodes ->
            val existingUpdated = nodes.map { node ->
                updatedNodesMap[node.id] ?: node
            }
            val existingIds = existingUpdated.map { it.id }.toSet()
            val nodesToAdd = snapshot.deletedSubtree
                .filter { it.id !in existingIds }
                .map { updatedNodesMap[it.id] ?: restoredNodes[it.id] ?: it }
            existingUpdated + nodesToAdd
        }

        // Rebuild indexes from the updated _allNodes to ensure consistency
        val allNodes = _allNodes.value
        val newNodesById = allNodes.associateBy { it.id }
        val newNodesByNumeric = allNodes.associateBy { it.numericId }
        updatemMindmapIndexes(MindmapIndexes(newNodesById, newNodesByNumeric))

        return true
    }


    override suspend fun reorderChildNode(
        parentId: String,
        draggedChildId: String,
        targetNeighborId: String,
        insertAfter: Boolean
    ): Boolean {
        val draggedNode = getNodeByID(draggedChildId) ?: return false
        if (draggedNode.parentNode?.id != parentId) {
            return false
        }
        return moveNode(
            draggedNodeId = draggedChildId,
            targetParentId = parentId,
            targetSiblingId = targetNeighborId,
            insertAfter = insertAfter,
            targetPosition = draggedNode.position
        )
    }

    override suspend fun moveNode(
        draggedNodeId: String,
        targetParentId: String,
        targetSiblingId: String?,
        insertAfter: Boolean,
        targetPosition: String?,
    ): Boolean {
        val draggedNode = getNodeByID(draggedNodeId) ?: return false
        val oldParentId = draggedNode.parentNode?.id ?: return false // Root node cannot be moved
        val oldParent = getNodeByID(oldParentId) ?: return false
        val targetParent = getNodeByID(targetParentId) ?: return false

        if (isInvalidMoveTarget(draggedNode, targetParent, targetSiblingId)) {
            return false
        }

        val effectivePosition = resolveEffectivePosition(targetParent, draggedNode, targetPosition)
        val now = System.currentTimeMillis()
        val updatedNodesMap = mutableMapOf<String, Node>()

        if (oldParent.id == targetParent.id) {
            val updatedParent = buildSameParentMove(
                parent = targetParent,
                draggedNode = draggedNode,
                targetSiblingId = targetSiblingId,
                insertAfter = insertAfter,
                targetPosition = targetPosition,
                effectivePosition = effectivePosition,
                timestamp = now,
                updatedNodesMap = updatedNodesMap,
            ) ?: return false
            propagateUpdatedParentToRoot(updatedParent, updatedNodesMap)
        } else {
            val updatedOldParent = buildOldParentAfterRemoval(
                oldParent = oldParent,
                draggedNodeId = draggedNode.id,
                timestamp = now,
            ) ?: return false
            updatedNodesMap[updatedOldParent.id] = updatedOldParent
            propagateUpdatedParentToRoot(updatedOldParent, updatedNodesMap)

            val freshTargetParent = updatedNodesMap[targetParentId] ?: getNodeByID(targetParentId) ?: targetParent
            val updatedTargetParent = buildTargetParentAfterInsertion(
                targetParent = freshTargetParent,
                draggedNode = draggedNode,
                targetSiblingId = targetSiblingId,
                insertAfter = insertAfter,
                effectivePosition = effectivePosition,
                timestamp = now,
                updatedNodesMap = updatedNodesMap,
            )
            propagateUpdatedParentToRoot(updatedTargetParent, updatedNodesMap)
        }

        _allNodes.update { currentNodes ->
            currentNodes.map { node -> updatedNodesMap[node.id] ?: node }
        }
        updatemMindmapIndexes(nodeUtils.loadAndIndexNodesByIds(rootNode))

        return true
    }

    private fun isInvalidMoveTarget(
        draggedNode: Node,
        targetParent: Node,
        targetSiblingId: String?,
    ): Boolean {
        if (draggedNode.id == targetParent.id) return true
        if (targetSiblingId != null && targetSiblingId == draggedNode.id) return true
        if (isDescendantOf(candidate = targetParent, ancestorId = draggedNode.id)) return true
        if (targetSiblingId != null && targetParent.childNodes.none { it.id == targetSiblingId }) {
            return true
        }
        return false
    }

    private fun isDescendantOf(candidate: Node, ancestorId: String): Boolean {
        var cursor: Node? = candidate.parentNode?.id?.let { getNodeByID(it) } ?: candidate.parentNode
        while (cursor != null) {
            if (cursor.id == ancestorId) return true
            cursor = cursor.parentNode?.id?.let { getNodeByID(it) } ?: cursor.parentNode
        }
        return false
    }

    private fun resolveEffectivePosition(
        targetParent: Node,
        draggedNode: Node,
        targetPosition: String?,
    ): String? {
        return if (targetParent.parentNode == null) {
            targetPosition ?: draggedNode.position ?: "right"
        } else {
            null
        }
    }

    private fun buildSameParentMove(
        parent: Node,
        draggedNode: Node,
        targetSiblingId: String?,
        insertAfter: Boolean,
        targetPosition: String?,
        effectivePosition: String?,
        timestamp: Long,
        updatedNodesMap: MutableMap<String, Node>,
    ): Node? {
        val children = parent.childNodes.toMutableList()
        val oldIndex = children.indexOfFirst { it.id == draggedNode.id }
        if (oldIndex == -1) return null

        val positionChanged = targetPosition != null && draggedNode.position != effectivePosition
        val wouldStayInPlace = if (targetSiblingId == null) {
            oldIndex == children.lastIndex
        } else {
            val targetIdx = children.indexOfFirst { it.id == targetSiblingId }
            (oldIndex == targetIdx - 1 && !insertAfter) || (oldIndex == targetIdx + 1 && insertAfter)
        }

        if (wouldStayInPlace && !positionChanged) {
            return null
        }

        children.removeAt(oldIndex)
        val insertIndex = computeInsertIndex(children, targetSiblingId, insertAfter)
        val updatedDragged = draggedNode.copy(
            position = effectivePosition,
            modificationDate = timestamp,
            childNodes = draggedNode.childNodes.toMutableList(),
        )
        children.add(insertIndex, updatedDragged)

        val updatedParent = parent.copy(
            childNodes = children,
            isFolded = false,
            modificationDate = timestamp,
        )
        updatedNodesMap[updatedParent.id] = updatedParent
        return updatedParent
    }

    private fun buildOldParentAfterRemoval(
        oldParent: Node,
        draggedNodeId: String,
        timestamp: Long,
    ): Node? {
        val children = oldParent.childNodes.toMutableList()
        val oldIndex = children.indexOfFirst { it.id == draggedNodeId }
        if (oldIndex == -1) return null
        children.removeAt(oldIndex)
        return oldParent.copy(
            childNodes = children,
            isFolded = if (children.isEmpty()) false else oldParent.isFolded,
            modificationDate = timestamp,
        )
    }

    private fun buildTargetParentAfterInsertion(
        targetParent: Node,
        draggedNode: Node,
        targetSiblingId: String?,
        insertAfter: Boolean,
        effectivePosition: String?,
        timestamp: Long,
        updatedNodesMap: MutableMap<String, Node>,
    ): Node {
        val children = targetParent.childNodes.toMutableList()
        val insertIndex = computeInsertIndex(children, targetSiblingId, insertAfter)
        val updatedDragged = draggedNode.copy(
            position = effectivePosition,
            modificationDate = timestamp,
            childNodes = draggedNode.childNodes.toMutableList(),
        )
        children.add(insertIndex, updatedDragged)
        val updatedTargetParent = targetParent.copy(
            childNodes = children,
            isFolded = false,
            modificationDate = timestamp,
        )
        updatedNodesMap[updatedTargetParent.id] = updatedTargetParent
        return updatedTargetParent
    }

    private fun computeInsertIndex(
        children: List<Node>,
        targetSiblingId: String?,
        insertAfter: Boolean,
    ): Int {
        if (targetSiblingId == null) return children.size
        val siblingIndex = children.indexOfFirst { it.id == targetSiblingId }
        if (siblingIndex == -1) return children.size
        return if (insertAfter) siblingIndex + 1 else siblingIndex
    }

    suspend fun generateNodeNumericID(): Int {
        val numericIndex = mindmapIndexes?.nodesByNumericIndex
        var newId = abs(Random.nextInt(UNDEFINED_NODE_ID))
        while (newId == 0 || numericIndex?.containsKey(newId) == true) {
            newId = abs(Random.nextInt(UNDEFINED_NODE_ID))
        }
        return newId
    }

    fun getNodeID(nodeNumericId: Int): String = "$NODE_ID_PREFIX$nodeNumericId"

    private fun sanitizeXmlString(input: String?): String {
        if (input.isNullOrEmpty()) return input ?: ""
        val sb = StringBuilder(input.length)
        var i = 0
        while (i < input.length) {
            val c = input[i]
            val code = c.code
            when {
                code == 0x9 || code == 0xA || code == 0xD -> sb.append(c)
                code in 0x20..0xD7FF -> sb.append(c)
                code in 0xE000..0xFFFD -> sb.append(c)
                c.isHighSurrogate() && i + 1 < input.length && input[i + 1].isLowSurrogate() -> {
                    sb.append(c)
                    sb.append(input[i + 1])
                    i++
                }
                else -> {
                    // Drop invalid XML characters (like 0x1f / unit separator and other control chars)
                }
            }
            i++
        }
        return sb.toString()
    }

    companion object {
        const val UNDEFINED_NODE_ID: Int = 2000000000
        const val FILE_EXTENSION = ".mm"
        const val NODE_ID_PREFIX = "ID_"
        const val CHARIOT_RETURN = "\n"
        const val TAB = "\t"
        private const val DEFAULT_MAP_VERSION = "freeplane 1.11.5"
        private const val RAW_XML_WRAPPER_TAG = "_fragment"
    }
}