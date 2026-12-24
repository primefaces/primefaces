# SelectManyCheckbox

SelectManyCheckbox is an extended version of the standard SelectManyCheckbox.

## Getting started with SelectManyCheckbox
SelectManyCheckbox usage is same as the standard one.

## Layouts
There are five layouts options for the checkboxes;

- **lineDirection** : Checkboxes are displayed horizontally
- **pageDirection** : Checkboxes are displayed vertically
- **grid** : Checkboxes are displayed in grid with given columns value.
- **responsive** : This is same as grid except, checkboxes are displayed vertically after a certain
    screen breakpoint.
- **custom** : In this mode, selectManyCheckbox leaves the layout to you using p:checkbox
    components. Next section provides more detail about this mode.

## Custom Layout
Custom layout is defined using the standalone checkbox components that match the selectItems of
the selectManyCheckbox by their itemIndex option. Note that in this mode selectManyCheckbox
does not render anything visible.

Following example uses customizable Grid CSS layout.


```xhtml
<p:selectManyCheckbox id="custom" value="#{checkboxView.selectedConsoles2}" layout="custom">
    <f:selectItem itemLabel="Xbox One" itemValue="Xbox One" />
    <f:selectItem itemLabel="PS4" itemValue="PS4" />
</p:selectManyCheckbox>
<div class="ui-grid ui-grid-responsive">
    <div class="ui-grid-row">
        <div class="ui-grid-col-6">
            <p:outputLabel for="opt1" value="Xbox One" style="display:block"/>
            <p:checkbox id="opt1" for="custom" itemIndex="0" />
        </div>
        <div class="ui-grid-col-6">
            <p:outputLabel for="opt2" value="PS4" style="display:block"/>
            <p:checkbox id="opt2" for="custom" itemIndex="1" />
        </div>
    </div>
</div>
```


## Client Side API
Component: _PrimeFaces.component.SelectManyCheckbox_


| Method | Params | Return Type | Description |
| --- | --- | --- | --- |
| disable() | - | void | Disables the input field |
| enable() | - | void | Enables the input field |

## Disabled Items
A disabled select item (`itemDisabled="true"`) cannot be selected, submitting it fails validation. See
[Disabled Select Items](/core/misc.md?id=disabled-select-items).

## Skinning
SelectManyCheckbox resides in a main container which _style_ and _styleClass_ attributes apply. As
skinning style classes are global, see the main theming section for more information. Following is
the list of structural style classes;

| Class | Applies | 
| --- | --- | 
.p-selectmanycheckbox | Main container element.
.p-checkbox | Container of a checkbox.
.p-checkbox-box | Container of checkbox icon.
.p-checkbox-icon | Checkbox icon.
