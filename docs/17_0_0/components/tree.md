# Tree

Tree is used for displaying hierarchical data and creating site navigations.

## Getting started with the Tree
Tree is populated with a _org.primefaces.model.TreeNode_ instance which corresponds to the root.

```xhtml
<p:tree value="#{treeBean.root}" var="node">
    <p:treeNode>
        <h:outputText value="#{node}"/>
    </p:treeNode>
</p:tree>
```
```java
public class TreeBean {
    private TreeNode root;

    public TreeBean() {
        root = DefaultTreeNode.builder()
                .child("Node 0", node0 -> node0
                        .expanded(true)
                        .child("Node 0.0")
                        .child("Node 0.1"))
                .child("Node 1", node1 -> node1
                        .child("Node 1.0"))
                .child("Node 2")
                .build();
    }
    //getter of root
}
```
## TreeNode vs p:TreeNode
TreeNode API is used to create the node model and consists of _org.primefaces.model.TreeNode_
instances, on the other hand _<p:treeNode />_ represents a component of type
_org.primefaces.component.tree.UITreeNode_. You can bind a TreeNode to a particular p:treeNode
using the _type_ name. Document Tree example in upcoming section demonstrates a sample usage.

## TreeNode API
TreeNode has a simple API to use when building the backing model. For example if you call
node.setExpanded(true) on a particular node, tree will render that node as expanded.

| Property | Type | Description |
| --- | --- | --- |
type | String | type of the treeNode name, default type name is "default".
data | Object | Encapsulated data
children | List<TreeNode> | List of child nodes
parent | TreeNode | Parent node
nodeKey | String | Key of the node, unique among its siblings, see [Node keys](#node-keys)
position | String | Position of the node in the tree, e.g. `0_1` for the second child of the first node. Set by PrimeFaces, read-only for applications
expanded | Boolean | Flag indicating whether the node is expanded or not
selected | Boolean | Flag indicating whether the node is selected or not
selectable | Boolean | Flag indicating whether the node can be selected

The nodes can be created with the constructors of `DefaultTreeNode` or with `DefaultTreeNode.builder()`. If your data
is a hierarchy already, the builder creates the nodes of all levels with one call:

```java
root = DefaultTreeNode.<Category>builder()
        .children(categories, Category::getChildren, (category, node) -> node
                .nodeKey(String.valueOf(category.getId()))
                .expanded(category.isOpen()))
        .build();
```

## Node Keys
By default a node is identified by its position in the tree. If the model changes between two requests, e.g. because it
is loaded from the database again and another user added a node, the position in the browser belongs to a different node
on the server. Define a key for the nodes to avoid this, either in the page:

```xhtml
<p:tree value="#{treeBean.root}" var="category" nodeKey="#{category.id}">
    <p:treeNode>
        <h:outputText value="#{category.name}"/>
    </p:treeNode>
</p:tree>
```

or in the model with `TreeNode#setNodeKey` or `nodeKey` of the builder. The key in the model wins.

* The key must be unique among the siblings and must not change. It doesn't need to be unique in the whole tree. Nodes
  with the same key as a sibling are displayed, but can't be selected or expanded.
* If the first node has a key, all nodes need one, otherwise an exception is thrown.
* Use the attribute if the tree can be empty and nodes are dropped into it: an empty model doesn't tell that its nodes have
  keys.
* The selection is kept when the model is replaced or filled again: `selection` contains the nodes of the new model with
  the same keys, nodes which don't exist anymore are removed. If nodes of the new model are selected already
  (`TreeNode#setSelected`), only these are selected. Nodes below a collapsed [lazy node](#lazy-loading) of the new model
  are removed as well, as they are not loaded; restore the expanded state in your model to keep them.
* The expanded state is not kept when the model is replaced, as it is part of the nodes: set `expanded` of the new nodes.
* An action on a node which doesn't exist anymore (e.g. expand, select, drop) fails with a `FacesException` instead of
  being executed on a different node.

The browser identifies a node by its node path, which is built from the keys or the positions, never from both:

Term | Example | Description
--- | --- | ---
`nodeKey` | `12` | Your own key of a node, optional
`position` | `0_1` | Indexes of the parents and the node. Always set by PrimeFaces
node path | `5_12` or `0_1` | Keys of the parents and the node if the tree has node keys, otherwise the position. It is rendered as `data-nodepath` and sent by the browser. Characters of a key other than letters, digits and `-` are escaped

## Dynamic Tree
Tree is non-dynamic by default and toggling happens on client-side. In order to enable ajax toggling
set dynamic setting to true.

```xhtml
<p:tree value="#{treeBean.root}" var="node" dynamic="true">
    <p:treeNode>
        <h:outputText value="#{node}"/>
    </p:treeNode>
</p:tree>
```
_Non-Dynamic:_ When toggling is set to client all the treenodes in model are rendered to the client
and tree is created, this mode is suitable for relatively small datasets and provides fast user
interaction. On the otherhand it’s not suitable for large data since all the data is sent to the client also
client side tree is stateless.

_Dynamic:_ Dynamic mode uses AJAX to fetch the treenodes from server side on demand, compared to
the client toggling, dynamic mode has the advantage of dealing with large data because only the
child nodes of the root node is sent to the client initially and whole tree is lazily populated. When a
node is expanded, tree only loads the children of the particular expanded node and send to the client
for display.

## Lazy Loading
As extension to the dynamic tree, the child nodes can be loaded when they are needed, with `lazy` of the builder.
It takes these functions:
- one to load the child data
- one to decide if the current data has no children (leaf), so that they don't have to be loaded to find out
- optional: one to configure the created nodes, see [Configure lazy nodes](#configure-lazy-nodes)

The functions are stored in the nodes, so they have to be serializable if the model is, e.g. in a `@ViewScoped` bean. Use
static methods like in the example, or a serializable bean.

The children of a node are only loaded when it is expanded, also if `dynamic` is `false`. So filtering and exporting a
TreeTable only consider the nodes loaded so far. If a selected node is expanded in checkbox mode, its loaded children are
selected as well, unless `propagateSelectionDown="false"` is set.

```xhtml
<p:tree value="#{treeBean.root}" var="node" nodeKey="#{node.name}" dynamic="true">
    <p:treeNode>
        <h:outputText value="#{node.name}"/>
    </p:treeNode>
</p:tree>
```
```java
@Named
@ViewScoped
public class TreeBean implements Serializable {

    private TreeNode<FileInfo> root;

    @PostConstruct
    public void init() {
        FacesContext context = FacesContext.getCurrentInstance();
        root = DefaultTreeNode.<FileInfo>builder()
                .data(new FileInfo(context.getExternalContext().getRealPath("/"), true))
                .lazy(TreeBean::listFiles, fileInfo -> !fileInfo.isDirectory())
                .build();
    }

    public static List<FileInfo> listFiles(FileInfo parentFolder) {
        List<FileInfo> result = new ArrayList<>();

        File[] files = new File(parentFolder.getPath()).listFiles();
        if (files != null) {
            for (File file : files) {
                result.add(new FileInfo(file.getAbsolutePath(), file.isDirectory()));
            }
        }

        return result;
    }

    public TreeNode getRoot() {
        return root;
    }

    @Getter
    public static class FileInfo implements Serializable {

        private String path;
        private String name;
        private boolean directory;

        public FileInfo(String path, boolean directory) {
            this.path = path;
            if (this.path.equals(File.separator)) {
                this.name = this.path;
            }
            else {
                String[] parts = path.split(File.separator.equals("\\") ? "\\\\" : File.separator);
                this.name = parts[parts.length - 1];
            }
            this.directory = directory;
        }
    }
}
```

Event listeners are also useful when dealing with huge amount of data. The idea for implementing
such a use case would be providing only the root and child nodes to the tree, use event listeners to
get the selected node and add new nodes to that particular tree at runtime.


### Configure lazy nodes
The load function only returns the data, PrimeFaces creates the nodes. By default they have the type `default`, are collapsed
and selectable. Pass a third function to `lazy` to change that. It is called once for each loaded child, with its data and
the builder of its node:

```java
root = DefaultTreeNode.<FileInfo>builder()
        .data(rootFolder)
        .lazy(TreeBean::listFiles,
                fileInfo -> !fileInfo.isDirectory(),
                (fileInfo, node) -> node
                        .type(fileInfo.isDirectory() ? "folder" : "file")
                        .selectable(!fileInfo.isDirectory()))
        .build();
```

```xhtml
<p:tree value="#{treeBean.root}" var="node" nodeKey="#{node.name}" dynamic="true">
    <p:treeNode type="folder" expandedIcon="pi pi-folder-open" collapsedIcon="pi pi-folder">
        <h:outputText value="#{node.name}"/>
    </p:treeNode>
    <p:treeNode type="file" icon="pi pi-file">
        <h:outputText value="#{node.name}"/>
    </p:treeNode>
</p:tree>
```

Property | Description
--- | ---
`type` | Type of the node, to choose its `p:treeNode`
`expanded` | Renders the node expanded, e.g. to restore the state after the model was created again. Its children are loaded right away.
`selectable` | Whether the node can be selected
`selected` | Whether the node is selected, only supported in checkbox mode
`nodeKey` | Key of the node, if it is not defined by the `nodeKey` attribute of the component

The children can't be set here, they are always loaded by the first function.

## Multiple TreeNode Types
It’s a common requirement to display different TreeNode types with a different UI (eg icon).
Suppose you’re using tree to visualize a company with different departments and different
employees, or a document tree with various folders, files each having a different formats (music,
video). In order to solve this, you can place more than one _<p:treeNode />_ components each having
a different type and use that "type" to bind TreeNode’s in your model. Following example
demonstrates a document explorer. Here is the final output to achieve;


Document Explorer is implemented with four different _<p:treeNode />_ components and additional
CSS skinning to visualize expanded/closed folder icons.

```xhtml
<p:tree value="#{bean.root}" var="doc">
    <p:treeNode expandedIcon="pi pi-folder-open" collapsedIcon="pi pi-folder">
        <h:outputText value="#{doc.name}"/>
    </p:treeNode>
    <p:treeNode type="document" icon="pi pi-file">
        <h:outputText value="#{doc.name}" />
    </p:treeNode>
    <p:treeNode type="picture" icon="pi pi-image">
        <h:outputText value="#{doc.name}" />
    </p:treeNode>
    <p:treeNode type="mp3" icon="pi pi-video">
        <h:outputText value="#{doc.name}" />
    </p:treeNode>
</p:tree>
```

```java
public class Bean {
    private TreeNode root;

    public Bean() {
        root = new DefaultTreeNode("root", null);
        TreeNode documents = new DefaultTreeNode("Documents", root);
        TreeNode pictures = new DefaultTreeNode("Pictures", root);
        TreeNode music = new DefaultTreeNode("Music", root);
        TreeNode work = new DefaultTreeNode("Work", documents);
        TreeNode primefaces = new DefaultTreeNode("PrimeFaces", documents);
        //Documents
        TreeNode expenses = new DefaultTreeNode("document", "Expenses.doc", work);
        TreeNode resume = new DefaultTreeNode("document", "Resume.doc", work);
        TreeNode refdoc = new DefaultTreeNode("document", "RefDoc.pages", primefaces);
        //Pictures
        TreeNode barca = new DefaultTreeNode("picture", "barcelona.jpg", pictures);
        TreeNode primelogo = new DefaultTreeNode("picture", "logo.jpg", pictures);
        TreeNode optimus = new DefaultTreeNode("picture", "optimus.png", pictures);
        //Music
        TreeNode turkish = new DefaultTreeNode("Turkish", music);
        TreeNode cemKaraca = new DefaultTreeNode("Cem Karaca", turkish);
        TreeNode erkinKoray = new DefaultTreeNode("Erkin Koray", turkish);
        TreeNode mogollar = new DefaultTreeNode("Mogollar", turkish);
        TreeNode nemalacak = new DefaultTreeNode("mp3", "Nem Alacak Felek Benim", cemKaraca);
        TreeNode resimdeki = new DefaultTreeNode("mp3", "Resimdeki Goz Yaslari", cemKaraca);
        TreeNode copculer = new DefaultTreeNode("mp3", "Copculer", erkinKoray);
        TreeNode oylebirgecer = new DefaultTreeNode("mp3", "Oyle Bir Gecer", erkinKoray);
        TreeNode toprakana = new DefaultTreeNode("mp3", "Toprak Ana", mogollar);
        TreeNode bisiyapmali = new DefaultTreeNode("mp3", "Bisi Yapmali", mogollar);
    }
        //getter of root
}
```
Integration between a TreeNode and a p:treeNode is the type attribute, for example music files in
document explorer are represented using TreeNodes with type "mp3", there’s also a p:treeNode
component with same type "mp3". This results in rendering all music nodes using that particular
p:treeNode representation which displays a note icon. Similarly document and pictures have their
own p:treeNode representations.

Folders on the other hand have two states whose icons are defined by _expandedIcon_ and
_collapsedIcon_ attributes.

## Filtering
Tree has built-in support for filtering that is enabled by using the `filterBy` or `filterFunction` property.

### `filterBy`

```xhtml
<p:tree value="#{treeBean.root}" var="node" filterBy="#{node.name}">
    <p:treeNode>
        <h:outputText value="#{node}"/>
    </p:treeNode>
</p:tree>
```
startsWith is the default filter method and filterMatchMode is used to customize this. Valid values
are _startsWith, endsWidth, contains, exact, lt, lte, gt, gte, equals_ and _in_.

### `filterFunction`

```xhtml
<p:tree value="#{treeBean.root}" var="node" filterFunction="#{bean.customFilter}">
    <p:treeNode>
        <h:outputText value="#{node}"/>
    </p:treeNode>
</p:tree>
```

```java
public boolean customFilter(TreeNode treeNode, Object filter, Locale locale) {
    // return true if the filter matches the tree node
}
```

## Selection
Node selection is a built-in feature of tree and it supports three different modes. Selection should be
a TreeNode for single case and an array of TreeNodes for multiple and checkbox cases, tree finds
the selected nodes and assign them to your selection model.


_single_ : Only one at a time can be selected, selection should be a TreeNode reference.
_multiple_ : Multiple nodes can be selected, selection should be a TreeNode[] reference.
_checkbox_ : Multiple selection is done with checkbox UI, selection should be a TreeNode[] reference.

```xhtml
<p:tree value="#{treeBean.root}" var="node" selectionMode="checkbox" selection="#{treeBean.selectedNodes}">
    <p:treeNode>
        <h:outputText value="#{node}"/>
    </p:treeNode>
</p:tree>
```
```java
public class TreeBean {
    private TreeNode root;
    private TreeNode[] selectedNodes;

    public TreeBean() {
        root = new DefaultTreeNode("Root", null);
        //populate nodes
    }
    //getters and setters
}
```
That’s it, now the checkbox based tree looks like below. When the form is submitted with a
command component like a button, selected nodes will be populated in selectedNodes property of
TreeBean.

In checkbox mode the selection is propagated to the children and the parents, see `propagateSelectionDown` and
`propagateSelectionUp`. This is done by the component, `DefaultTreeNode` is sufficient. To select a node in Java including
its children and parents, use `TreeSelection.select(node, true)`; `TreeNode#setSelected` only changes the node itself.

## Node Caching
When caching is turned on by default, dynamically loaded nodes will be kept in memory so re-
expanding a node will not trigger a server side request. In case it’s set to false, collapsing the node
will remove the children and expanding it later causes the children nodes to be fetched from server
again.

## Handling Node Click
If you need to execute custom javascript when a treenode is clicked, use the _onNodeClick_ attribute.
Your javascript method will be invoked with passing the HTML element of the _node_ and the click
_event_ as parameters. In case you have datakey defined, you can access datakey on client side by
using node.attr(‘data-datakey’) that represents the data represented by the backing tree model.

## DragDrop
Tree nodes can be reordered within a single tree and can even be transferred between multiple trees
using dragdrop. For a single tree enable draggable and droppable options.


```xhtml
<p:tree value="#{treeBean.root}" var="node" draggable="true" droppable="true">
    <p:treeNode>
        <h:outputText value="#{node}"/>
    </p:treeNode>
</p:tree>
```
For multiple trees, use a scope attribute to match them and configure dragdrop options depending
on your case, following example has 2 trees where one is the source and other is the target. Target
can also be reordered within itself.

```xhtml
<p:tree value="#{treeBean.root1}" var="node" draggable="true" droppable="false" dragdropScope="myscope">
    <p:treeNode>
        <h:outputText value="#{node}"/>
    </p:treeNode>
</p:tree>
<p:tree value="#{treeBean.root2}" var="node" draggable="true" droppable="true" dragdropScope="myscope">
    <p:treeNode>
        <h:outputText value="#{node}"/>
    </p:treeNode>
</p:tree>
```
Two additional options exist for further configuration, _dragMode_ defines the target node that would
be dropped, default value is _self_ and other values are _parent_ and _ancestor_. _dropRestrict_ on the other
hand, can restrict the drop target to be within the parent by setting it to _sibling_.

### Prevent dropping on certain nodes

The `onDrop` attribute can be used to prevent dropping of certain nodes on certain nodes.

```java
public boolean onDrop(TreeDragDropInfo info) {
    // return true if info.getDragNode() or info.getDragNodes() can be dropped on info.getDropNode()
}
```

### Dropped nodes

`TreeDragDropEvent#getDroppedNode()` and `getDroppedNodes()` return the nodes in the target tree. They are the same as the
drag nodes, unless the nodes were copied.

## Horizontal Tree
Default orientation of tree is vertical, setting it to horizontal displays nodes in an horizontal layout.
All features of vertical tree except dragdrop is available for horizontal tree as well.


## ContextMenu
Tree has special integration with context menu, you can even match different context menus with
different tree nodes using _nodeType_ option of context menu that matches the tree node type. Note
that selection must be enabled in tree component for context menu integration.

```xhtml
<p:contextMenu for="tree">
    <p:menuitem value="View" update="messages" action="#{bean.view}" icon="pi pi-search" />
    <p:menuitem value="View" update="tree" action="#{bean.delete}" icon="pi pi-times" />
</p:contextMenu>
<p:tree id="tree" value="#{bean.root}" var="node" selectionMode="single" selection="#{bean.selectedNode}">
    <p:treeNode>
        <h:outputText value="#{node}" />
    </p:treeNode>
</p:tree>
```

## Icons
The toggle and filter icons are icon tokens of the theme (see [Theming](/core/theming.md?id=icons)), the node icons
(`icon`, `expandedIcon`, `collapsedIcon` of `p:treeNode`) are set by the application:

```css
.custom-icons-tree {
    --p-tree-toggle-collapsed-icon: var(--p-icon-plus);
    --p-tree-toggle-expanded-icon: var(--p-icon-minus);
}
```

The toggler is rendered as `<span class="p-tree-toggler p-icon p-tree-toggle-icon">`, its state is
`aria-expanded` of the node (`li`); horizontal: `p-tree-horizontal-toggle-icon` (`--p-tree-horizontal-toggle-collapsed-icon`
/ `--p-tree-horizontal-toggle-expanded-icon`), the state is the `p-treenode-collapsed` class of the node. The filter
icon is `p-icon p-icon-search p-tree-filter-icon` (`--p-tree-filter-icon`).

## Skinning
Tree resides in a container element which `style` and `styleClass` options apply. Following is the list of
structural style classes;

| Class | Applies |
| --- | --- |
.p-tree | Main container
.p-tree-container | Root node container.
.p-treenode | Tree node
.p-treenode-content | Tree node content
.p-treenode-icon | Tree node icon
.p-tree-toggler | Toggle icon
.p-treenode-label | Tree node label
.p-treenode-parent | Nodes with children
.p-treenode-leaf | Nodes without children

As skinning style classes are global, see the main theming section for more information.

To remove border and padding add `p-noborder` style class to the component using the `styleClass` attribute.
