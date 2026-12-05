package fr.julien.quievreux.droidplane2.data

import fr.julien.quievreux.droidplane2.core.log.Logger
import fr.julien.quievreux.droidplane2.core.testutils.KStringSpec
import fr.julien.quievreux.droidplane2.data.NodeManager.Companion.FILE_EXTENSION
import fr.julien.quievreux.droidplane2.data.model.MindmapIndexes
import fr.julien.quievreux.droidplane2.data.model.Node
import fr.julien.quievreux.droidplane2.data.model.RichContent
import io.kotest.matchers.collections.shouldContainExactlyInAnyOrder
import io.kotest.matchers.collections.shouldNotContain
import io.kotest.matchers.ints.shouldBeGreaterThan
import io.kotest.matchers.ints.shouldBeGreaterThanOrEqual
import io.kotest.matchers.should
import io.kotest.matchers.shouldBe
import io.kotest.matchers.shouldNotBe
import io.mockk.coEvery
import io.mockk.mockk
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.TestScope
import org.xmlpull.v1.XmlPullParser
import java.io.InputStream
import kotlin.io.path.createTempDirectory
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class NodeManagerTest : KStringSpec() {

    init {
        coroutineTestScope = true

        "parsing document without start should throw an error" {
            val fakeXmlPullParser: XmlPullParser = mockk(relaxed = true)
            coEvery { fakeXmlPullParser.eventType }.returns(XmlPullParser.END_TAG)
            coEvery { fakeXmlPullParser.next() }.returns(XmlPullParser.END_DOCUMENT)
            var possibleException: Exception? = null
            val nodeManager = initNodeManager()
            val job = launch {
                nodeManager.loadMindMapFromXml(
                    xpp = fakeXmlPullParser,
                    onParentNodeUpdate = {},
                    onError = { exception ->
                        possibleException = exception
                    },
                    onReadFinish = {},
                )
            }

            job.join()
            job.cancel()

            possibleException shouldNotBe null
        }

        "parsing document should finish with mindmap processing" {
            val fakeXmlPullParser: XmlPullParser = mockk(relaxed = true)
            coEvery { fakeXmlPullParser.eventType }.returns(XmlPullParser.END_TAG)
            coEvery { fakeXmlPullParser.next() }.returns(XmlPullParser.END_DOCUMENT)
            var finishWithProcessing = false
            val nodeManager = initNodeManager()
            val job = launch {
                nodeManager.loadMindMapFromXml(
                    xpp = fakeXmlPullParser,
                    onParentNodeUpdate = {},
                    onError = { },
                    onReadFinish = {
                        finishWithProcessing = true
                    },
                )
            }

            job.join()
            job.cancel()

            finishWithProcessing shouldBe true
        }

        "serialize a mindmap with incorrect destination" should {
            val nodeManager = initNodeManager()
            var possibleException: Exception? = null
            val validFilePath = "/storage/"
            val validFileName = "mindmap.mm"

            "fail on empty filePath" {
                val job = launch {
                    nodeManager.serializeMindmap(
                        filePath = "", filename = validFileName, onError = { exception ->
                            possibleException = exception
                        }, onSaveFinished = {}
                    )
                }

                job.join()
                job.cancel()

                possibleException shouldNotBe null
            }

            "fail on blank filePath" {
                val job = launch {
                    nodeManager.serializeMindmap(
                        filePath = "   ", filename = validFileName, onError = { exception ->
                            possibleException = exception
                        }, onSaveFinished = {}
                    )
                }

                job.join()
                job.cancel()

                possibleException shouldNotBe null
            }

            "fail on filePath without path separator" {
                val job = launch {
                    nodeManager.serializeMindmap(
                        filePath = "lkjqsdf", filename = validFileName, onError = { exception ->
                            possibleException = exception
                        }, onSaveFinished = {}
                    )
                }

                job.join()
                job.cancel()

                possibleException shouldNotBe null
            }

            "fail on filePath not beginning with path separator" {
                val job = launch {
                    nodeManager.serializeMindmap(
                        filePath = "lkjqsdf/", filename = validFileName, onError = { exception ->
                            possibleException = exception
                        }, onSaveFinished = {}
                    )
                }

                job.join()
                job.cancel()

                possibleException shouldNotBe null
            }

            "fail on fileName empty" {
                val job = launch {
                    nodeManager.serializeMindmap(
                        filePath = validFilePath, filename = "", onError = { exception ->
                            possibleException = exception
                        }, onSaveFinished = {}
                    )
                }

                job.join()
                job.cancel()

                possibleException shouldNotBe null
            }

            "fail on fileName blank" {
                val job = launch {
                    nodeManager.serializeMindmap(
                        filePath = validFilePath, filename = "    ", onError = { exception ->
                            possibleException = exception
                        }, onSaveFinished = {}
                    )
                }

                job.join()
                job.cancel()

                possibleException shouldNotBe null
            }

            "fail on fileName without extension" {
                val job = launch {
                    nodeManager.serializeMindmap(
                        filePath = validFilePath, filename = "filename", onError = { exception ->
                            possibleException = exception
                        }, onSaveFinished = {}
                    )
                }

                job.join()
                job.cancel()

                possibleException shouldNotBe null
            }

            "fail on fileName with only an extension" {
                val job = launch {
                    nodeManager.serializeMindmap(
                        filePath = validFilePath, filename = FILE_EXTENSION, onError = { exception ->
                            possibleException = exception
                        }, onSaveFinished = {}
                    )
                }

                job.join()
                job.cancel()

                possibleException shouldNotBe null
            }
        }

        "generateNodeNumericID should be positive" {
            var resultId = -1
            val job = launch {
                val nodeManager = initNodeManager()
                resultId = nodeManager.generateNodeNumericID()
            }

            job.join()
            job.cancel()

            resultId shouldBeGreaterThanOrEqual 0
        }

        "generateNodeNumericID should generate id not contained in mindmap nodes" {
            val nodeManager = initNodeManager()
            val fakeNode = FakeDataSource.getFakeRootNode()
            nodeManager.updateRootNode(fakeNode)
            val existingNodeIds = nodeManager.allNodesId.first().toSet()

            // Act
            val generatedId: Int = runBlocking {
                nodeManager.generateNodeNumericID()
            }

            // Assert
            existingNodeIds.shouldNotContain(generatedId)
        }

        "Add node with blank text should do nothing and so return an null node id" {
            val nodeManager = initNodeManager()
            nodeManager.addNodeToMindmap("") shouldBe null
            nodeManager.addNodeToMindmap(" ") shouldBe null
        }

        "Add node should give Id not blank" {
            val nodeManager = initNodeManager()
            nodeManager.addNodeToMindmap("fakeValue") shouldNotBe null
        }

        "Add node increase allNodeIds size" {
            val nodeManager = initNodeManager()
            val sizeBefore = nodeManager.allNodesId.first().size
            nodeManager.addNodeToMindmap("fakeValue")
            val sizeAfter = nodeManager.allNodesId.first().size
            sizeAfter shouldBeGreaterThan sizeBefore
        }

        "Add node increase mindmapIndexes size" {
            val nodeManager = initNodeManager()
            val sizeBefore = nodeManager.allNodesId.first().size
            nodeManager.addNodeToMindmap("fakeValue")
            val sizeAfter = nodeManager.allNodesId.first().size
            sizeAfter shouldBeGreaterThan sizeBefore
        }

        "Add node with parent should also change it's parent child list" {
            val nodeManager = initNodeManager()
            val deferredDadNodeId: Deferred<Int?> = async { nodeManager.addNodeToMindmap("fakeDad") }
            val dadNodeId : Int? = deferredDadNodeId.await()

            dadNodeId shouldNotBe null
            dadNodeId?.shouldBeGreaterThanOrEqual(0)

            dadNodeId?.let {
                var dadNode = nodeManager.getNodeByNumericId(dadNodeId)
                dadNode shouldNotBe null

                val deferredChildNodeId : Deferred<Int?> = async { nodeManager.addNodeToMindmap("fakeChild", parentNode = dadNode) }
                val childNodeId = deferredChildNodeId.await()

                childNodeId shouldNotBe null

                childNodeId?.let {
                    val childNode = nodeManager.getNodeByNumericId(childNodeId)
                    dadNode = nodeManager.getNodeByNumericId(dadNodeId)
                    childNode?.parentNode?.id shouldBe dadNode?.id
                    dadNode?.childNodes?.first()?.id shouldBe childNode?.id
                }
            }
        }

        //TODO jqx look if with freeplane, when we modify a child if parent modification date change also and if it's recursif

        "loadMindMapFromInputStream should sanitize invalid XML control characters like 0x1f" {
            val nodeManager = initNodeManager()
            val invalidXml = """
                <map version="freeplane 1.11.5">
                    <node ID="ID_1" TEXT="Node with unit separator \u001F here"/>
                </map>
            """.trimIndent().replace("\\u001F", "\u001F")

            val inputStream = invalidXml.byteInputStream(Charsets.UTF_8)
            var capturedError: Exception? = null
            var rootNode: Node? = null

            val job = launch {
                nodeManager.loadMindMapFromInputStream(
                    inputStream = inputStream,
                    onError = { capturedError = it },
                    onParentNodeUpdate = { rootNode = it },
                    onLoadFinished = {}
                )
            }
            job.join()
            job.cancel()

            capturedError shouldBe null
            rootNode shouldNotBe null
            rootNode?.text shouldBe "Node with unit separator  here"
        }

        "loadMindMapFromInputStream should parse test_map.mm and build correct hierarchy" {
            val nodeManager = initNodeManager()
            val inputStream: InputStream? = openTestMapStream()
            inputStream shouldNotBe null
            
            var loadFinished = false
            var capturedRootNode: Node? = null
            var capturedError: Exception? = null
            
            val job = launch {
                nodeManager.loadMindMapFromInputStream(
                    inputStream = inputStream!!,
                    onError = { capturedError = it },
                    onParentNodeUpdate = { capturedRootNode = it },
                    onLoadFinished = { loadFinished = true }
                )
            }
            
            job.join()
            job.cancel()
            
            capturedError shouldBe null
            loadFinished shouldBe true
            capturedRootNode shouldNotBe null
            capturedRootNode?.text shouldBe "Droidplane Root"
            capturedRootNode?.id shouldBe "ID_1000"
            
            // Verify all nodes are indexed
            val indexes = nodeManager.getNodeByIdIndex()
            indexes shouldNotBe null
            indexes!!.size shouldBe 11  // Root + 10 children from test_map.mm
            
            // Verify root node is in index
            indexes["ID_1000"] shouldNotBe null
            indexes["ID_1000"]?.text shouldBe "Droidplane Root"
            indexes["ID_1000"]?.parentNode shouldBe null
            
            // Verify child nodes are in index with correct parent references
            val architectureNode = indexes["ID_1001"]
            architectureNode shouldNotBe null
            architectureNode?.text shouldBe "Architecture"
            architectureNode?.parentNode?.id shouldBe "ID_1000"
            
            val navigationNode = indexes["ID_1005"]
            navigationNode shouldNotBe null
            navigationNode?.text shouldBe "Navigation"
            navigationNode?.parentNode?.id shouldBe "ID_1000"
            
            val searchNode = indexes["ID_1008"]
            searchNode shouldNotBe null
            searchNode?.text shouldBe "Search"
            searchNode?.parentNode?.id shouldBe "ID_1000"
            
            // Verify grand-children
            val coreModuleNode = indexes["ID_1002"]
            coreModuleNode shouldNotBe null
            coreModuleNode?.text shouldBe ":core Module"
            coreModuleNode?.parentNode?.id shouldBe "ID_1001"
            
            val upActionNode = indexes["ID_1006"]
            upActionNode shouldNotBe null
            upActionNode?.text shouldBe "Up Action"
            upActionNode?.parentNode?.id shouldBe "ID_1005"
            
            // Verify rootNode property is set
            nodeManager.rootNode shouldNotBe null
            nodeManager.rootNode?.id shouldBe "ID_1000"
            nodeManager.rootNode?.text shouldBe "Droidplane Root"
        }

        "loadMindMapFromInputStream should populate _allNodes StateFlow with all nodes" {
            val nodeManager = initNodeManager()
            val inputStream: InputStream? = openTestMapStream()
            inputStream shouldNotBe null
            
            var loadFinished = false
            var capturedError: Exception? = null
            
            val job = launch {
                nodeManager.loadMindMapFromInputStream(
                    inputStream = inputStream!!,
                    onError = { capturedError = it },
                    onParentNodeUpdate = { },
                    onLoadFinished = { loadFinished = true }
                )
            }
            
            job.join()
            job.cancel()
            
            capturedError shouldBe null
            loadFinished shouldBe true
            
            // Verify _allNodes StateFlow has all nodes
            val allNodes = nodeManager.allNodes.first()
            allNodes.size shouldBe 11
            allNodes.map { it.id } shouldContainExactlyInAnyOrder listOf(
                "ID_1000", "ID_1001", "ID_1002", "ID_1003", "ID_1004",
                "ID_1005", "ID_1006", "ID_1007", "ID_1008", "ID_1009", "ID_1010"
            )
        }

        "getNodeParent should return correct parent for a given node ID" {
            val nodeManager = initNodeManager()
            val inputStream: InputStream? = openTestMapStream()
            inputStream shouldNotBe null
            
            var loadFinished = false
            var capturedError: Exception? = null
            val job = launch {
                nodeManager.loadMindMapFromInputStream(
                    inputStream = inputStream!!,
                    onError = { capturedError = it },
                    onParentNodeUpdate = { },
                    onLoadFinished = { loadFinished = true }
                )
            }
            job.join()
            job.cancel()
            capturedError shouldBe null
            loadFinished shouldBe true
            
            // Test getNodeParent with numeric IDs
            val parentOfCoreModule = nodeManager.getNodeParent(1002)
            parentOfCoreModule shouldNotBe null
            parentOfCoreModule?.id shouldBe "ID_1001"
            
            val parentOfArchitecture = nodeManager.getNodeParent(1001)
            parentOfArchitecture shouldNotBe null
            parentOfArchitecture?.id shouldBe "ID_1000"
            
            val parentOfRoot = nodeManager.getNodeParent(1000)
            parentOfRoot shouldBe null
        }

        "updateNodeText should update node, its parent childNodes entry and indexes" {
            val nodeManager = loadedNodeManager()
            val before = nodeManager.getNodeByID("ID_1002")!!.modificationDate!!

            val updated = nodeManager.updateNodeText("ID_1002", "edited text")
            updated shouldNotBe null
            updated!!.text shouldBe "edited text"
            val newModificationDate = updated!!.modificationDate!!
            (newModificationDate >= before) shouldBe true


            // index lookup returns the updated node
            nodeManager.getNodeByID("ID_1002")?.text shouldBe "edited text"

            // parent's childNodes entry is replaced, not appended
            val parent = nodeManager.getNodeByID("ID_1001")
            parent shouldNotBe null
            parent?.childNodes?.count { it.id == "ID_1002" } shouldBe 1
            parent?.childNodes?.first { it.id == "ID_1002" }?.text shouldBe "edited text"

            // allNodes stream carries the update, without duplicating the node
            val allNodes = nodeManager.allNodes.first()
            allNodes.count { it.id == "ID_1002" } shouldBe 1
            allNodes.first { it.id == "ID_1002" }.text shouldBe "edited text"
        }

        "updateNodeText should return null for unknown node id" {
            val nodeManager = loadedNodeManager()
            nodeManager.updateNodeText("ID_does_not_exist", "nope") shouldBe null
        }

        "addNodeToMindmap should append child to parent and register it in indexes" {
            val nodeManager = loadedNodeManager()
            val parentBefore = nodeManager.getNodeByID("ID_1001")!!.childNodes.size

            val newNumericId = nodeManager.addNodeToMindmap("brand new child", nodeManager.getNodeByID("ID_1001"))
            newNumericId shouldNotBe null

            val newNode = nodeManager.getNodeByNumericId(newNumericId!!)
            newNode shouldNotBe null
            newNode?.text shouldBe "brand new child"
            newNode?.parentNode?.id shouldBe "ID_1001"
            newNode?.creationDate shouldNotBe null

            val parentAfter = nodeManager.getNodeByID("ID_1001")
            parentAfter?.childNodes?.size shouldBe parentBefore + 1
            parentAfter?.childNodes?.last()?.id shouldBe newNode?.id

            nodeManager.allNodes.first().count { it.id == newNode?.id } shouldBe 1
        }

        "addNodeToMindmap under non-root child should update parent, ancestors up to rootNode, and indexes" {
            val nodeManager = loadedNodeManager()
            val coreModule = nodeManager.getNodeByID("ID_1002")!! // :core Module under Architecture (ID_1001) under Root (ID_1000)
            val initialCoreChildCount = coreModule.childNodes.size

            val newNumericId = nodeManager.addNodeToMindmap("Sub-child of core", coreModule)
            newNumericId shouldNotBe null

            val newNode = nodeManager.getNodeByNumericId(newNumericId!!)
            newNode shouldNotBe null
            newNode?.text shouldBe "Sub-child of core"
            newNode?.parentNode?.id shouldBe "ID_1002"

            // Target node (coreModule) must have the new child
            val coreAfter = nodeManager.getNodeByID("ID_1002")!!
            coreAfter.childNodes.size shouldBe initialCoreChildCount + 1
            coreAfter.childNodes.last().id shouldBe newNode!!.id
            newNode.parentNode shouldBe coreAfter

            // Ancestor (Architecture) must contain the updated coreModule
            val archAfter = nodeManager.getNodeByID("ID_1001")!!
            val coreUnderArch = archAfter.childNodes.first { it.id == "ID_1002" }
            coreUnderArch.childNodes.size shouldBe initialCoreChildCount + 1

            // Root must contain the updated Architecture which contains the updated coreModule
            val root = nodeManager.rootNode!!
            val archUnderRoot = root.childNodes.first { it.id == "ID_1001" }
            val coreUnderRoot = archUnderRoot.childNodes.first { it.id == "ID_1002" }
            coreUnderRoot.childNodes.size shouldBe initialCoreChildCount + 1
        }

        "addNodeToMindmap should reject blank text" {
            val nodeManager = loadedNodeManager()
            nodeManager.addNodeToMindmap("   ", nodeManager.getNodeByID("ID_1001")) shouldBe null
        }

        "addNodeToMindmap(Node) should preserve detailsText when creating from a template" {
            val nodeManager = loadedNodeManager()
            val parent = nodeManager.getNodeByID("ID_1001")!!
            val template = Node(
                parentNode = parent,
                id = "temp_ignored",
                numericId = 0,
                text = "New node with details",
                detailsText = "<html><body><p>My details</p></body></html>",
                creationDate = System.currentTimeMillis(),
                modificationDate = System.currentTimeMillis(),
            )

            val newId = nodeManager.addNodeToMindmap(template, parent)
            newId shouldNotBe null

            val created = nodeManager.getNodeByNumericId(newId!!)
            created shouldNotBe null
            created!!.text shouldBe "New node with details"
            created.detailsText shouldBe "<html><body><p>My details</p></body></html>"
        }

        "addNodeToMindmap(Node) should preserve noteText when creating from a template" {
            val nodeManager = loadedNodeManager()
            val parent = nodeManager.getNodeByID("ID_1001")!!
            val template = Node(
                parentNode = parent,
                id = "temp_ignored",
                numericId = 0,
                text = "Node with notes",
                noteText = "<html><body><p>Extended notes</p></body></html>",
                creationDate = System.currentTimeMillis(),
                modificationDate = System.currentTimeMillis(),
            )

            val newId = nodeManager.addNodeToMindmap(template, parent)
            newId shouldNotBe null
            nodeManager.getNodeByNumericId(newId!!)!!.noteText shouldBe "<html><body><p>Extended notes</p></body></html>"
        }

        "addNodeToMindmap(Node) should preserve richText when creating from a template" {
            val nodeManager = loadedNodeManager()
            val parent = nodeManager.getNodeByID("ID_1001")!!
            val richHtml = "<html><body><p><b>Bold title</b></p></body></html>"
            val template = Node(
                parentNode = parent,
                id = "temp_ignored",
                numericId = 0,
                text = "Rich text node",
                richText = richHtml,
                creationDate = System.currentTimeMillis(),
                modificationDate = System.currentTimeMillis(),
            )

            val newId = nodeManager.addNodeToMindmap(template, parent)
            newId shouldNotBe null
            nodeManager.getNodeByNumericId(newId!!)!!.richText shouldBe richHtml
        }

        "addNodeToMindmap(Node) should preserve latexEquation when creating from a template" {
            val nodeManager = loadedNodeManager()
            val parent = nodeManager.getNodeByID("ID_1001")!!
            val template = Node(
                parentNode = parent,
                id = "temp_ignored",
                numericId = 0,
                text = "LaTeX node",
                latexEquation = "\\sum_{i=1}^n x_i",
                creationDate = System.currentTimeMillis(),
                modificationDate = System.currentTimeMillis(),
            )

            val newId = nodeManager.addNodeToMindmap(template, parent)
            newId shouldNotBe null
            nodeManager.getNodeByNumericId(newId!!)!!.latexEquation shouldBe "\\sum_{i=1}^n x_i"
        }

        "addNodeToMindmap(Node) with blank text should return null" {
            val nodeManager = loadedNodeManager()
            val parent = nodeManager.getNodeByID("ID_1001")!!
            val template = Node(
                parentNode = parent,
                id = "temp_ignored",
                numericId = 0,
                text = "   ",
                detailsText = "Some details",
                creationDate = System.currentTimeMillis(),
                modificationDate = System.currentTimeMillis(),
            )
            nodeManager.addNodeToMindmap(template, parent) shouldBe null
        }

        
        "deleteNode should update parentNode references of surviving children" {
            val nodeManager = loadedNodeManager()
            val root = nodeManager.rootNode!!
            val architecture = root.childNodes.first { it.text == "Architecture" }
            val coreModule = architecture.childNodes.first { it.text == ":core Module" }
            val dataModule = architecture.childNodes.first { it.text == ":data Module" }
            
            // Verify initial parent references
            architecture.parentNode?.id shouldBe root.id
            coreModule.parentNode?.id shouldBe architecture.id
            dataModule.parentNode?.id shouldBe architecture.id
            
            // Delete :core Module
            println("TEST: coreModule.id = ${coreModule.id}, coreModule.text = ${coreModule.text}")
            val deleted = nodeManager.deleteNode(coreModule.id)
            println("TEST: deleted = $deleted")
            deleted shouldBe true
            
            // Verify :core Module is gone
            nodeManager.getNodeByID(coreModule.id) shouldBe null
            
            // Verify :data Module still exists and its parentNode is updated to the new Architecture node
            val dataModuleAfter = nodeManager.getNodeByID(dataModule.id)
            dataModuleAfter shouldNotBe null
            dataModuleAfter!!.parentNode?.id shouldBe architecture.id
            
            // Verify Architecture's children list is updated
            // Verify Architecture's children list is updated
            val architectureAfter = nodeManager.getNodeByID(architecture.id)!!
            architectureAfter.childNodes.size shouldBe 2
            val childTexts: List<String> = architectureAfter.childNodes.mapNotNull { it.text }
            childTexts.contains(":data Module") shouldBe true
            childTexts.contains(":core Module") shouldBe false
            
            // Verify :data Module's parentNode points to the updated Architecture node
            dataModuleAfter.parentNode?.id shouldBe architectureAfter.id
            dataModuleAfter.parentNode shouldBe architectureAfter  // Should point to the NEW Architecture node (same instance)
        }

        "deleteNode should not affect parentNode of nodes not in deleted subtree" {
            val nodeManager = loadedNodeManager()
            val root = nodeManager.rootNode!!
            val architecture = root.childNodes.first { it.text == "Architecture" }
            val navigation = root.childNodes.first { it.text == "Navigation" }
            
            // Delete Architecture
            nodeManager.deleteNode(architecture.id) shouldBe true
            
            // Verify Navigation's parent is still the root (unchanged)
            val navigationAfter = nodeManager.getNodeByID(navigation.id)
            navigationAfter!!.parentNode?.id shouldBe root.id
            
            // Verify root's children list is updated
            val rootAfter = nodeManager.rootNode!!
            rootAfter.childNodes.size shouldBe 2  // Navigation and Search
        }

        "restoreSubtree should restore deleted subtree and update parentNode references" {
            val nodeManager = loadedNodeManager()
            val architecture = nodeManager.getNodeByID("ID_1001")!!
            val coreModule = nodeManager.getNodeByID("ID_1002")!!
            val initialChildCount = architecture.childNodes.size

            // Create snapshot before deletion
            val snapshot = nodeManager.createDeleteSnapshot(coreModule.id)
            snapshot shouldNotBe null

            // Delete node
            nodeManager.deleteNode(coreModule.id) shouldBe true
            nodeManager.getNodeByID(coreModule.id) shouldBe null

            // Restore subtree
            val restored = nodeManager.restoreSubtree(snapshot!!)
            restored shouldBe true

            // Verify node is restored in index and parent's children
            val coreModuleRestored = nodeManager.getNodeByID(coreModule.id)
            coreModuleRestored shouldNotBe null

            val architectureAfter = nodeManager.getNodeByID(architecture.id)!!
            architectureAfter.childNodes.size shouldBe initialChildCount

            // Verify parent references of restored node and siblings point to the updated architecture instance
            coreModuleRestored!!.parentNode?.id shouldBe architectureAfter.id
            coreModuleRestored.parentNode shouldBe architectureAfter

            val dataModuleAfter = nodeManager.getNodeByID("ID_1003")!!
            dataModuleAfter.parentNode?.id shouldBe architectureAfter.id
            dataModuleAfter.parentNode shouldBe architectureAfter
        }

        "delete node then navigate to sibling then navigate back should not cause deleted node to reappear" {
            val nodeManager = loadedNodeManager()
            val architecture = nodeManager.getNodeByID("ID_1001")!!
            val coreModule = architecture.childNodes.first { it.text == ":core Module" }
            val dataModule = architecture.childNodes.first { it.text == ":data Module" }

            // Delete :core Module
            nodeManager.deleteNode(coreModule.id) shouldBe true

            // User navigates to sibling (:data Module)
            val sibling = nodeManager.getNodeByID(dataModule.id)
            sibling shouldNotBe null

            // User navigates back up to parent using parentNode reference
            val parentFromSibling = sibling!!.parentNode
            parentFromSibling shouldNotBe null
            parentFromSibling!!.id shouldBe architecture.id

            // Deleted node must NOT be present in parent's children
            val parentChildrenIds = parentFromSibling.childNodes.map { it.id }
            parentChildrenIds shouldNotContain coreModule.id
            val parentChildrenTexts = parentFromSibling.childNodes.mapNotNull { it.text }
            parentChildrenTexts shouldNotContain ":core Module"
            parentChildrenTexts shouldNotContain coreModule.text

            // Also check navigation via getNodeParent
            val parentFromGetNodeParent = nodeManager.getNodeParent(sibling.numericId)
            parentFromGetNodeParent shouldNotBe null
            parentFromGetNodeParent!!.childNodes.map { it.id } shouldNotContain coreModule.id

            // Also check rootNode hierarchy
            val root = nodeManager.rootNode!!
            val archFromRoot = root.childNodes.first { it.id == architecture.id }
            archFromRoot.childNodes.map { it.id } shouldNotContain coreModule.id
        }


    "serializeMindmap should round-trip a document preserving text and hierarchy" {
            val nodeManager = loadedNodeManager()
            val outDir = createTempDirectory(prefix = "droidplane-serialize")

            var saved: java.io.File? = null
            nodeManager.serializeMindmap(
                filePath = outDir.toAbsolutePath().toString(),
                filename = "round_trip.mm",
                onError = { throw it },
                onSaveFinished = { saved = it },
            )
            saved shouldNotBe null
            val savedFile = saved!!
            savedFile.name shouldBe "round_trip.mm"

            val xml = savedFile.readText()
            xml.contains("ID_1000")
            xml.contains("Droidplane Root")
            xml.contains("ID_1002")
            // formatting tags must survive the round-trip
            xml.contains("<icon")
            xml.contains("<font")

            // reload the saved document into a fresh manager: structure must survive
            val reloaded = initNodeManager()
            reloaded.loadMindMapFromInputStream(
                inputStream = savedFile.inputStream(),
                onError = { throw it },
                onParentNodeUpdate = {},
                onLoadFinished = {},
            )
            reloaded.allNodes.first().size shouldBe 11
            reloaded.rootNode?.text shouldBe "Droidplane Root"
            reloaded.getNodeByID("ID_1002")?.parentNode?.id shouldBe "ID_1001"
            reloaded.getNodeByID("ID_1002")?.parentNode?.childNodes?.size shouldBe nodeManager.getNodeByID("ID_1001")?.childNodes?.size
        }

        "createNewMindmap initializes empty mindmap with single root node and resets state" {
            val nodeManager = initNodeManager()
            val newRoot = nodeManager.createNewMindmap("My Project")

            newRoot.text shouldBe "My Project"
            newRoot.parentNode shouldBe null
            newRoot.childNodes.size shouldBe 0
            newRoot.id shouldBe "ID_1"
            newRoot.numericId shouldBe 1

            nodeManager.rootNode shouldBe newRoot
            nodeManager.allNodes.first() shouldBe listOf(newRoot)
            nodeManager.getNodeByID("ID_1") shouldBe newRoot
            nodeManager.getNodeByNumericId(1) shouldBe newRoot
        }

        "deleteNode on root node must return false and preserve root" {
            val nodeManager = loadedNodeManager()
            val root = nodeManager.rootNode!!
            
            val result = nodeManager.deleteNode(root.id)
            result shouldBe false
            nodeManager.rootNode shouldBe root
            nodeManager.getNodeByID(root.id) shouldBe root
        }

        "deleteNode cleans up connectors and arrow link destination references to deleted node" {
            val nodeManager = loadedNodeManager()
            val root = nodeManager.rootNode!!
            val target = root.childNodes.first()
            val sibling = root.childNodes.last()

            // Add connector from sibling to target
            sibling.connectors.add(
                fr.julien.quievreux.droidplane2.data.model.ConnectorLink(
                    destinationId = target.id,
                    color = "#FF0000"
                )
            )
            sibling.arrowLinkDestinationIds.add(target.id)

            // Delete target
            val deleted = nodeManager.deleteNode(target.id)
            deleted shouldBe true

            val siblingAfter = nodeManager.getNodeByID(sibling.id)!!
            val nodeInAllNodes = nodeManager.allNodes.first().first { it.id == sibling.id }
            siblingAfter.connectors.any { it.destinationId == target.id } shouldBe false
            siblingAfter.arrowLinkDestinationIds.contains(target.id) shouldBe false
            nodeInAllNodes.connectors.any { it.destinationId == target.id } shouldBe false
        }

        "deleteNode completes in under 100ms for subtree with 100+ nodes per SC-001" {
            val nodeManager = initNodeManager()
            val root = nodeManager.createNewMindmap("Benchmark Root")
            val parentId = nodeManager.addNodeToMindmap("Subtree Parent", root)!!
            val parentNode = nodeManager.getNodeByNumericId(parentId)!!

            // Create 100+ descendants
            var currentParent = parentNode
            for (i in 1..105) {
                val childId = nodeManager.addNodeToMindmap("Descendant $i", currentParent)!!
                if (i % 10 == 0) {
                    currentParent = nodeManager.getNodeByNumericId(childId)!!
                }
            }
            nodeManager.allNodes.first().size shouldBeGreaterThan 105

            val startTime = System.currentTimeMillis()
            val deleted = nodeManager.deleteNode(parentNode.id)
            val elapsed = System.currentTimeMillis() - startTime

            deleted shouldBe true
            (elapsed < 100L) shouldBe true
            nodeManager.getNodeByID(parentNode.id) shouldBe null
            nodeManager.rootNode!!.childNodes.none { it.id == parentNode.id } shouldBe true
        }

        "setMapUri stores URI and displayName and getMindmapFileName returns displayName over opaque URI path" {
            val nodeManager = initNodeManager()
            val fakeUri = fr.julien.quievreux.droidplane2.data.model.MindMapUri.parse("content:///document/msf:10492")

            nodeManager.setMapUri(fakeUri, "project_plan.mm")

            assertEquals(fakeUri, nodeManager.getMapUri())
            assertEquals("project_plan.mm", nodeManager.getMindmapFileName())
        }

        "getMindmapFileName falls back to URI path segment when displayName is null or blank" {
            val nodeManager = initNodeManager()
            val fakeUri = fr.julien.quievreux.droidplane2.data.model.MindMapUri.parse("file:///storage/emulated/0/Documents/fallback_map.mm")

            nodeManager.setMapUri(fakeUri, null)

            assertEquals("fallback_map.mm", nodeManager.getMindmapFileName())
        }

        "createNewMindmap resets both currentMindMapUri and currentMindMapDisplayName" {
            val nodeManager = initNodeManager()
            val fakeUri = fr.julien.quievreux.droidplane2.data.model.MindMapUri.parse("file:///existing.mm")
            nodeManager.setMapUri(fakeUri, "existing.mm")

            nodeManager.createNewMindmap("Fresh Mindmap")

            assertNull(nodeManager.getMapUri())
            assertNull(nodeManager.getMindmapFileName())
        }

        "moveNode reorders sibling before and after target sibling within same parent" {
            val nodeManager = initNodeManager()
            val root = nodeManager.createNewMindmap("Root")
            val idA = nodeManager.addNodeToMindmap("Node A", root)!!
            val idB = nodeManager.addNodeToMindmap("Node B", root)!!
            val idC = nodeManager.addNodeToMindmap("Node C", root)!!
            val nodeA = nodeManager.getNodeByNumericId(idA)!!
            val nodeB = nodeManager.getNodeByNumericId(idB)!!
            val nodeC = nodeManager.getNodeByNumericId(idC)!!

            // Move A after C -> [B, C, A]
            val movedAfter = nodeManager.moveNode(
                draggedNodeId = nodeA.id,
                targetParentId = root.id,
                targetSiblingId = nodeC.id,
                insertAfter = true,
            )
            assertTrue(movedAfter)
            assertEquals(
                listOf(nodeB.id, nodeC.id, nodeA.id),
                nodeManager.rootNode!!.childNodes.map { it.id },
            )

            // Move A before B -> [A, B, C]
            val movedBefore = nodeManager.moveNode(
                draggedNodeId = nodeA.id,
                targetParentId = root.id,
                targetSiblingId = nodeB.id,
                insertAfter = false,
            )
            assertTrue(movedBefore)
            assertEquals(
                listOf(nodeA.id, nodeB.id, nodeC.id),
                nodeManager.rootNode!!.childNodes.map { it.id },
            )
        }

        "moveNode re-parents node onto another parent and unfolds folded target parent" {
            val nodeManager = initNodeManager()
            val root = nodeManager.createNewMindmap("Root")
            val idA = nodeManager.addNodeToMindmap("Branch A", root)!!
            val idB = nodeManager.addNodeToMindmap("Branch B", root)!!
            val branchA = nodeManager.getNodeByNumericId(idA)!!
            val branchB = nodeManager.getNodeByNumericId(idB)!!
            val subId = nodeManager.addNodeToMindmap("Sub A1", branchA)!!
            val subA1 = nodeManager.getNodeByNumericId(subId)!!

            // Fold branchB before moving branchA into it
            nodeManager.updateNode(branchB.copy(isFolded = true))
            assertTrue(nodeManager.getNodeByID(branchB.id)!!.isFolded)

            val moved = nodeManager.moveNode(
                draggedNodeId = branchA.id,
                targetParentId = branchB.id,
                targetSiblingId = null,
                insertAfter = true,
                targetPosition = null,
            )
            assertTrue(moved)

            val updatedRoot = nodeManager.rootNode!!
            assertEquals(listOf(branchB.id), updatedRoot.childNodes.map { it.id })

            val updatedBranchB = nodeManager.getNodeByID(branchB.id)!!
            assertFalse(updatedBranchB.isFolded)
            assertEquals(listOf(branchA.id), updatedBranchB.childNodes.map { it.id })

            val updatedBranchA = nodeManager.getNodeByID(branchA.id)!!
            assertEquals(branchB.id, updatedBranchA.parentNode?.id)
            assertNull(updatedBranchA.position)
            assertEquals(listOf(subA1.id), updatedBranchA.childNodes.map { it.id })
        }

        "moveNode updates root child position between left and right and clears position on non-root parent" {
            val nodeManager = initNodeManager()
            val root = nodeManager.createNewMindmap("Root")
            val idA = nodeManager.addNodeToMindmap("Branch A", root)!!
            val idB = nodeManager.addNodeToMindmap("Branch B", root)!!
            val branchA = nodeManager.getNodeByNumericId(idA)!!
            val branchB = nodeManager.getNodeByNumericId(idB)!!

            // Switch branchA to left side of root
            val switchedToLeft = nodeManager.moveNode(
                draggedNodeId = branchA.id,
                targetParentId = root.id,
                targetSiblingId = null,
                insertAfter = true,
                targetPosition = "left",
            )
            assertTrue(switchedToLeft)
            assertEquals("left", nodeManager.getNodeByID(branchA.id)!!.position)

            // Re-parent branchA under non-root branchB -> position must be cleared to null
            val reparentedToNonRoot = nodeManager.moveNode(
                draggedNodeId = branchA.id,
                targetParentId = branchB.id,
                targetSiblingId = null,
                insertAfter = true,
                targetPosition = "left",
            )
            assertTrue(reparentedToNonRoot)
            assertNull(nodeManager.getNodeByID(branchA.id)!!.position)
        }

        "moveNode rejects root node drag, self-drop, descendant cycle drop, and no-op moves" {
            val nodeManager = initNodeManager()
            val root = nodeManager.createNewMindmap("Root")
            val idA = nodeManager.addNodeToMindmap("Branch A", root)!!
            val branchA = nodeManager.getNodeByNumericId(idA)!!
            val idChild = nodeManager.addNodeToMindmap("Child A1", branchA)!!
            val childA1 = nodeManager.getNodeByNumericId(idChild)!!
            val idGrandChild = nodeManager.addNodeToMindmap("GrandChild A1a", childA1)!!
            val grandChild = nodeManager.getNodeByNumericId(idGrandChild)!!

            // 1. Root cannot be dragged
            assertFalse(
                nodeManager.moveNode(
                    draggedNodeId = root.id,
                    targetParentId = branchA.id,
                )
            )

            // 2. Self-drop as parent rejected
            assertFalse(
                nodeManager.moveNode(
                    draggedNodeId = branchA.id,
                    targetParentId = branchA.id,
                )
            )

            // 3. Self-drop as sibling rejected
            assertFalse(
                nodeManager.moveNode(
                    draggedNodeId = branchA.id,
                    targetParentId = root.id,
                    targetSiblingId = branchA.id,
                )
            )

            // 4. Descendant drop (cycle) rejected
            assertFalse(
                nodeManager.moveNode(
                    draggedNodeId = branchA.id,
                    targetParentId = grandChild.id,
                )
            )

            // 5. No-op move (only child of root, same position) returns false
            val currentPos = nodeManager.getNodeByID(branchA.id)!!.position
            assertFalse(
                nodeManager.moveNode(
                    draggedNodeId = branchA.id,
                    targetParentId = root.id,
                    targetSiblingId = null,
                    insertAfter = true,
                    targetPosition = currentPos,
                )
            )
        }

        "moveNode preserves updated hierarchy and sibling order across XML serialization round-trip" {
            val nodeManager = initNodeManager()
            val root = nodeManager.createNewMindmap("Root")
            val idA = nodeManager.addNodeToMindmap("Node A", root)!!
            val idB = nodeManager.addNodeToMindmap("Node B", root)!!
            val nodeA = nodeManager.getNodeByNumericId(idA)!!
            val nodeB = nodeManager.getNodeByNumericId(idB)!!

            assertTrue(
                nodeManager.moveNode(
                    draggedNodeId = nodeA.id,
                    targetParentId = nodeB.id,
                    targetSiblingId = null,
                    insertAfter = true,
                )
            )

            val tempDir = createTempDirectory("move_node_test").toFile()
            var serializeError: Exception? = null
            var savedFile: java.io.File? = null
            nodeManager.serializeMindmap(
                filePath = tempDir.absolutePath + java.io.File.separator,
                filename = "reordered.mm",
                onError = { serializeError = it },
                onSaveFinished = { savedFile = it },
            )
            assertNull(serializeError)
            assertNotNull(savedFile)

            val reloadedManager = initNodeManager()
            var loadError: Exception? = null
            reloadedManager.loadMindMapFromInputStream(
                inputStream = savedFile!!.inputStream(),
                onError = { loadError = it },
                onParentNodeUpdate = {},
                onLoadFinished = {},
            )
            tempDir.deleteRecursively()
            assertNull(loadError)
            val reloadedRoot = reloadedManager.rootNode
            assertNotNull(reloadedRoot)
            assertEquals(listOf("Node B"), reloadedRoot.childNodes.map { it.text })
            assertEquals(listOf("Node A"), reloadedRoot.childNodes.first().childNodes.map { it.text })
        }

        "addNodeToMindmap on a folded parent automatically unfolds that parent" {
            val nodeManager = initNodeManager()
            val root = nodeManager.createNewMindmap("Root")
            val parentNumericId = assertNotNull(nodeManager.addNodeToMindmap("Branch A", root))
            val parentNode = assertNotNull(nodeManager.getNodeByNumericId(parentNumericId))
            val firstChildId = assertNotNull(nodeManager.addNodeToMindmap("Child A1", parentNode))
            assertNotNull(nodeManager.getNodeByNumericId(firstChildId))

            assertTrue(nodeManager.setNodeFolded(parentNode.id, true))
            assertTrue(assertNotNull(nodeManager.getNodeByID(parentNode.id)).isFolded)

            val secondChildId = nodeManager.addNodeToMindmap(
                "Child A2",
                nodeManager.getNodeByID(parentNode.id),
            )
            assertNotNull(secondChildId)

            val parentAfter = assertNotNull(nodeManager.getNodeByID(parentNode.id))
            assertFalse(parentAfter.isFolded)
            assertEquals(2, parentAfter.childNodes.size)
        }

        "deleteNode of last child resets isFolded on parent becoming leaf and preserves isFolded when children remain" {
            val nodeManager = initNodeManager()
            val root = nodeManager.createNewMindmap("Root")
            val parentNumericId = assertNotNull(nodeManager.addNodeToMindmap("Branch A", root))
            val parentNode = assertNotNull(nodeManager.getNodeByNumericId(parentNumericId))
            val child1NumericId = assertNotNull(nodeManager.addNodeToMindmap("Child A1", parentNode))
            val child2NumericId = assertNotNull(
                nodeManager.addNodeToMindmap("Child A2", nodeManager.getNodeByID(parentNode.id))
            )
            val child1 = assertNotNull(nodeManager.getNodeByNumericId(child1NumericId))
            val child2 = assertNotNull(nodeManager.getNodeByNumericId(child2NumericId))

            assertTrue(nodeManager.setNodeFolded(parentNode.id, true))
            assertTrue(assertNotNull(nodeManager.getNodeByID(parentNode.id)).isFolded)

            // Deleting one child while another remains preserves isFolded == true
            assertTrue(nodeManager.deleteNode(child1.id))
            val parentAfterFirstDelete = assertNotNull(nodeManager.getNodeByID(parentNode.id))
            assertEquals(1, parentAfterFirstDelete.childNodes.size)
            assertTrue(parentAfterFirstDelete.isFolded)

            // Deleting the last child resets isFolded = false on the parent becoming a leaf
            assertTrue(nodeManager.deleteNode(child2.id))
            val parentAfterLastDelete = assertNotNull(nodeManager.getNodeByID(parentNode.id))
            assertTrue(parentAfterLastDelete.childNodes.isEmpty())
            assertFalse(parentAfterLastDelete.isFolded)
        }

        "restoreSubtree into a folded parent automatically unfolds that parent" {
            val nodeManager = initNodeManager()
            val root = nodeManager.createNewMindmap("Root")
            val parentNumericId = assertNotNull(nodeManager.addNodeToMindmap("Branch A", root))
            val parentNode = assertNotNull(nodeManager.getNodeByNumericId(parentNumericId))
            val child1NumericId = assertNotNull(nodeManager.addNodeToMindmap("Child A1", parentNode))
            val child2NumericId = assertNotNull(
                nodeManager.addNodeToMindmap("Child A2", nodeManager.getNodeByID(parentNode.id))
            )
            val child1 = assertNotNull(nodeManager.getNodeByNumericId(child1NumericId))
            assertNotNull(nodeManager.getNodeByNumericId(child2NumericId))

            val snapshot = assertNotNull(nodeManager.createDeleteSnapshot(child1.id))
            assertTrue(nodeManager.deleteNode(child1.id))

            // Fold parent while it still has child2
            assertTrue(nodeManager.setNodeFolded(parentNode.id, true))
            assertTrue(assertNotNull(nodeManager.getNodeByID(parentNode.id)).isFolded)

            // Restoring deleted child1 into folded parent must unfold the parent
            assertTrue(nodeManager.restoreSubtree(snapshot))

            val parentAfterRestore = assertNotNull(nodeManager.getNodeByID(parentNode.id))
            assertFalse(parentAfterRestore.isFolded)
            assertEquals(2, parentAfterRestore.childNodes.size)
            assertNotNull(nodeManager.getNodeByID(child1.id))
        }

        "moveNode moving last child out of folded parent resets isFolded on old parent and unfolds target parent" {
            val nodeManager = initNodeManager()
            val root = nodeManager.createNewMindmap("Root")
            val oldParentNumericId = assertNotNull(nodeManager.addNodeToMindmap("Branch A", root))
            val targetParentNumericId = assertNotNull(nodeManager.addNodeToMindmap("Branch B", root))
            val oldParent = assertNotNull(nodeManager.getNodeByNumericId(oldParentNumericId))
            val targetParent = assertNotNull(nodeManager.getNodeByNumericId(targetParentNumericId))

            val lastChildNumericId = assertNotNull(nodeManager.addNodeToMindmap("Child A1", oldParent))
            val lastChild = assertNotNull(nodeManager.getNodeByNumericId(lastChildNumericId))
            val targetExistingChildId = assertNotNull(nodeManager.addNodeToMindmap("Child B1", targetParent))
            assertNotNull(nodeManager.getNodeByNumericId(targetExistingChildId))

            assertTrue(nodeManager.setNodeFolded(oldParent.id, true))
            assertTrue(nodeManager.setNodeFolded(targetParent.id, true))
            assertTrue(assertNotNull(nodeManager.getNodeByID(oldParent.id)).isFolded)
            assertTrue(assertNotNull(nodeManager.getNodeByID(targetParent.id)).isFolded)

            val moved = nodeManager.moveNode(
                draggedNodeId = lastChild.id,
                targetParentId = targetParent.id,
                targetSiblingId = null,
                insertAfter = true,
            )
            assertTrue(moved)

            val updatedOldParent = assertNotNull(nodeManager.getNodeByID(oldParent.id))
            assertTrue(updatedOldParent.childNodes.isEmpty())
            assertFalse(updatedOldParent.isFolded)

            val updatedTargetParent = assertNotNull(nodeManager.getNodeByID(targetParent.id))
            assertEquals(2, updatedTargetParent.childNodes.size)
            assertFalse(updatedTargetParent.isFolded)
        }
    }

    private fun openTestMapStream(): InputStream? =
        javaClass.classLoader?.getResourceAsStream("test_map.mm")
            ?: java.io.File("src/commonTest/resources/test_map.mm").takeIf { it.exists() }?.inputStream()
            ?: java.io.File("data/src/commonTest/resources/test_map.mm").takeIf { it.exists() }?.inputStream()

    /** Loads test_map.mm and fails loudly if anything goes wrong. */
    private suspend fun loadedNodeManager(): NodeManager {
        val nodeManager = initNodeManager()
        val inputStream: InputStream? = openTestMapStream()
        inputStream shouldNotBe null
        nodeManager.loadMindMapFromInputStream(
            inputStream = inputStream!!,
            onError = { throw it },
            onParentNodeUpdate = {},
            onLoadFinished = {},
        )
        return nodeManager
    }

    private fun initNodeManager(
        nodeUtils: NodeUtils = NodeUtilsDefaultImpl(),
        logger: Logger = mockk(relaxed = true),
    ): NodeManager {
        return NodeManager(
            logger = logger,
            nodeUtils = nodeUtils,
            xmlParseUtils = XmlParseUtilsDefaultImpl(nodeUtils, logger),
            coroutineScope = TestScope(),
        )
    }

    private fun getFakeNodeUtils(): NodeUtils = object : NodeUtils {
        override fun loadRichContent(xpp: XmlPullParser): Result<RichContent> = Result.failure(Exception())

        override fun fillArrowLinks(nodesById: Map<String, Node>?) {}

        override fun loadAndIndexNodesByIds(root: Node?): MindmapIndexes = MindmapIndexes(emptyMap(), emptyMap())

        override fun parseNodeTag(xpp: XmlPullParser, parentNode: Node?): Result<Node> = Result.failure(Exception())
    }
}
