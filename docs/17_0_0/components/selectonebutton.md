# SelectOneButton

SelectOneButton is an input component to do a single select.

## Getting started with SelectOneButton
SelectOneButton usage is same as selectOneRadio component, buttons just replace the radios.

## Accessibility

The options are backed by native radio inputs: the group is rendered as a `role="radiogroup"` element, each visible
button text is a `label` element bound to its hidden radio input, and keyboard interaction (Tab into the group, arrow
keys to move the selection, Space to select) is native browser behavior.

Use `p:outputLabel` to give the radio group an accessible name; it renders a valid `for` attribute pointing at the
first radio input and additionally names the group via `aria-labelledby`:

```xhtml
<p:outputLabel for="paymentMethod" value="Payment method"/>
<p:selectOneButton id="paymentMethod" value="#{buttonView.paymentMethod}">
    <f:selectItem itemLabel="PayPal" itemValue="PayPal"/>
    <f:selectItem itemLabel="Cash" itemValue="Cash"/>
</p:selectOneButton>
```

Without an attached `p:outputLabel`, the `label` attribute is rendered as `aria-label` on the radio group:

```xhtml
<p:selectOneButton value="#{buttonView.paymentMethod}" label="Payment method">
    ...
</p:selectOneButton>
```

Keyboard focus lands on the hidden radio inputs; the component reflects it by adding the `p-state-focus` class to the
corresponding button container.

## Separated Layout
With `layout="separated"` the options are displayed as individual buttons with a gap between them instead of one joined
group. They wrap onto the next line if there is not enough space. The gap is the design token `--p-selectbutton-gap`.

```xhtml
<p:selectOneButton value="#{buttonView.paymentMethod}" layout="separated">
    <f:selectItem itemLabel="PayPal" itemValue="PayPal"/>
    <f:selectItem itemLabel="Cash" itemValue="Cash"/>
</p:selectOneButton>
```

The separated layout is not intended for use inside of a `p:inputGroup`, which joins its children. The `custom` facet is
ignored in this layout.

## Custom Layout
SelectOneButton provides a flexible layout option so that buttons can be located anywhere on the page with custom styling.

There are two ways of using a custom layout. Referenced and via a facet named `custom`.
Note that the facet variant offers better accessibility.

### Referenced
This is implemented by setting layout option to custom. In custom mode, selectOneButton renders hidden inputs and custom buttons are placed as siblings in the parent container.

```xhtml
<p:selectOneButton id="customButton" value="#{buttonView.paymentMethod}" layout="custom">
    <f:selectItem itemLabel="PayPal" itemValue="PayPal"/>
    <f:selectItem itemLabel="Bitcoin" itemValue="Bitcoin"/>
    <f:selectItem itemLabel="Cash" itemValue="Cash"/>
</p:selectOneButton>

<div class="flex flex-wrap justify-content-start mt-3">
    <div class="payment-button paypal" role="radio" tabindex="0">
        <i class="pi pi-paypal payment-icon"></i>
        <div class="payment-title">PayPal</div>
        <div class="payment-tagline">Secure online payment</div>
    </div>
    <div class="payment-button bitcoin" role="radio" tabindex="0">
        <i class="pi pi-bitcoin payment-icon"></i>
        <div class="payment-title">Bitcoin</div>
        <div class="payment-tagline">Cryptocurrency payment</div>
    </div>
    <div class="payment-button cash" role="radio" tabindex="0">
        <i class="pi pi-money-bill payment-icon"></i>
        <div class="payment-title">Cash</div>
        <div class="payment-tagline">Pay on delivery</div>
    </div>
</div>
```

Custom buttons should have `role="radio"` attribute and be placed in the same parent container as the selectOneButton component. The order of buttons should match the order of selectItems.

### Facet

This is implemented by adding custom components to a facet named `custom`.

```xhtml
<p:selectOneButton id="customButton" value="#{buttonView.color}">
    <f:selectItem itemLabel="Red" itemValue="Red"/>
    <f:selectItem itemLabel="Green" itemValue="Green"/>
    <f:selectItem itemLabel="Blue" itemValue="Blue"/>

    <f:facet name="custom">
        <div class="custom-button" role="radio" tabindex="0">
            <span class="legend" style="background:red; display:inline-block; width:1rem; height:1rem; border-radius:0.25rem; vertical-align:middle; margin-right:0.5rem;"/> Red
        </div>
        <div class="custom-button" role="radio" tabindex="0">
            <span class="legend" style="background:green; display:inline-block; width:1rem; height:1rem; border-radius:0.25rem; vertical-align:middle; margin-right:0.5rem;"/> Green
        </div>
        <div class="custom-button" role="radio" tabindex="0">
            <span class="legend" style="background:blue; display:inline-block; width:1rem; height:1rem; border-radius:0.25rem; vertical-align:middle; margin-right:0.5rem;"/> Blue
        </div>
    </f:facet>
</p:selectOneButton>
```

Custom buttons should have `role="radio"` attribute and be placed within the custom facet. The order of buttons should match the order of selectItems. When a custom facet is present, the layout is automatically set to "custom".

## Client Side API
Component: _PrimeFaces.component.SelectOneButton_

| Method | Params | Return Type | Description | 
| --- | --- | --- | --- | 
enable() | - | void | Enables the component.
disable() | - | void | Disables the component.
getSelectedValue() | - | String | Returns the value of the selected button, `null` without selection.
selectValue(value) | value: itemValue | void | Selects the button with the given value, without the change callback and behavior.

## Disabled Items
A disabled select item (`itemDisabled="true"`) cannot be selected, submitting it fails validation. See
[Disabled Select Items](/core/misc.md?id=disabled-select-items).

## Skinning
SelectOneButton resides in a main container which _style_ and _styleClass_ attributes apply. As
skinning style classes are global, see the main theming section for more information. Following is
the list of structural style classes;

| Class | Applies | 
| --- | --- | 
.p-selectonebutton | Main container element.
.p-button | Container element of an option.
.p-button-text | Visible label element of an option.

## Confirmation

Attach `p:confirm` to ask before changing the value. Cancelling leaves the selection unchanged and does not send the change AJAX request. Confirming applies the selection and then runs the change listener. Both mouse and keyboard interactions support confirmation.

```xhtml
<p:selectOneButton value="#{bean.value}">
    <f:selectItem itemLabel="A" itemValue="A" />
    <f:selectItem itemLabel="B" itemValue="B" />
    <p:ajax listener="#{bean.onChange}" update="messages" />
    <p:confirm message="Apply this change?" />
</p:selectOneButton>

<p:confirmDialog global="true">
    <p:commandButton value="Yes" type="button" styleClass="p-confirmdialog-yes" />
    <p:commandButton value="No" type="button" styleClass="p-confirmdialog-no" />
</p:confirmDialog>
```

For a confirmation popup, use `type="popup"` on `p:confirm` and a global `p:confirmPopup` with `p-confirm-popup-yes` and `p-confirm-popup-no` buttons.
